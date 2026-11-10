# Edge and Add-ons

Revision 2026-10-22, amended 2026-11-10 ([ADR-0016](adr/0016-accounts-and-api-keys.md): accounts, API
keys, reading first and uploading second). This document records the deployment topology that follows from one decision:
**the edge is the product.** A box in the house — a Raspberry Pi — receives the own weather station,
stores what it measures and shows it, with no account and no internet. Everything beyond that is an
add-on, and the portal is one of them. The decisions behind this shape are
[ADR-0014](adr/0014-addon-extension-points.md) (how add-ons attach) and
[ADR-0015](adr/0015-repository-split.md) (which repository each part lives in).

Nothing in [05-architecture-target.md](05-architecture-target.md) about the model, the provider SPI or
the per-source report changes. What changes is *where* the bundles run and *what the kernel may
depend on*.

## The three things that get deployed

| Deployable | Runs where | Contains | Without it |
| --- | --- | --- | --- |
| **Edge** | Raspberry Pi in the house, ARM64, Java 21 | kernel + whichever add-ons are installed, served over HTTP on the local network | nothing to see |
| **Portal** | our server | kernel + DWD ingest + multi-tenant persistence + accounts; serves reports to edges and the web app | the edge shows the station only |
| **Web app** | browser; from the edge's Jetty *and* from the portal | one Vue application, `ui/outlook` grown up | — |

The edge and the portal are **two bndruns over one bundle set**, not two code bases. The portal is
the bigger assembly; the edge is the smaller one with a different repository implementation and
different sources. The web app is the same application in both places, with a login only when it
talks to the portal.

## The edge kernel

What runs when nothing else is installed, and what every add-on may rely on:

| Bundle | Role on the edge |
| --- | --- |
| `model`, `api` | the model and the contracts |
| `core` | site registry, `WeatherService`, `WeatherDataSink`, report assembly — **minus solar**, see below |
| `repository.file` | one XMI file per site and report, the archive, in a folder on the SD card or a USB stick |
| `provider.ecowitt` | the WS90/WS80 over rtl_433, pushed through `WeatherDataSink.append` (`M-17`) |
| `rest` | the HTTP API (`/api/v1`, [ADR-0008](adr/0008-rest-api-design.md)) — no longer deferred |
| web app | served as static resources from the same Jetty |
| `runtime.edge` | Configurator defaults and the bndrun |

**The kernel has one source: the own station.** A site is still the subject ([ADR-0009](adr/0009-site-as-central-entity.md)):
the station is bound to a site with a manual binding and `Origin.LOCAL_STATION`, exactly as `M-17`
says. The first-run experience is: install, name the site, pick the station from what rtl_433 hears,
values appear.

**No DWD on the edge.** `ingest`, `transport`, `grib2`, `org.gecko.ucar.netcdf` and all
`provider.dwd.*` bundles never resolve into the edge bndrun. The GRIB2 and NetCDF decoding, the
subset-on-ingest and the hourly downloads are exactly the load that moves to the portal — that is
the point of the split.

**Core loses its solar dependency.** Today `org.gecko.weather.core` has `org.gecko.weather.solar` on its
buildpath and `ReportAssembler` calls `SolarDatasets` directly. In the add-on model solar is one
enricher among several and the kernel must not know it. [ADR-0014](adr/0014-addon-extension-points.md)
turns the call around: core offers `ReportEnricher`, solar implements it.

### Offline is the normal case, not the failure case

The edge is designed from the assumption that the internet is absent. Having it is the add-on.

- **The local repository is the truth on the edge.** Station values are written to `repository.file`
  first, always, before anything else happens to them. The UI reads from the local `WeatherService`,
  never from the portal directly.
- **The last report stays.** When the portal add-on is installed and the connection drops, the last
  fetched datasets remain in the report with their `issuedAt`, `expectedRefresh` and horizon. Nothing
  is deleted because it could not be refreshed.
- **Staleness is a quality, not a guess.** A dataset whose `expectedRefresh` has passed is marked
  `Quality.DEGRADED` in its `Uncertainty` by the kernel on read (`INT-7`, `INT-8`), with the note
  saying how late it is. A dataset past its horizon is still returned — the consumer decides, as
  [ADR-0013](adr/0013-values-per-source.md) says — but it carries the marker.
- **The UI shows what exists.** No forecast installed or no forecast reachable: the forecast panels
  are absent, not empty. The station panel is always there. One rule serves both "add-on not
  installed" and "add-on offline", so it is built once.

## Add-ons

Every add-on is a set of bundles that resolves into the edge bndrun and registers against one of the
kernel's extension points ([ADR-0014](adr/0014-addon-extension-points.md)). None of them is required;
each one is useful alone; some depend on another.

| Add-on | Extension point | Adds | Needs | Where |
| --- | --- | --- | --- | --- |
| **Portal client** | `WeatherDataSink` (incoming); in step two also `ObservationForwarder` (outgoing) | the site's DWD datasets fetched from the portal. Step two: station observations pushed back, store-and-forward | a portal account and an API key of it ([ADR-0016](adr/0016-accounts-and-api-keys.md)); for step two a key linked to a device | OSS |
| **Solar** | `ReportEnricher` | sun position per timestep, day events | nothing | OSS |
| **PV** | `ReportEnricher`, `PvMeter` consumer | plant profile, shading by obstacles and horizon, expected output per hour and day | Solar; radiation from the portal client for a forecast, station radiation alone for nowcast | private |
| **Fronius** | `PvMeter` | actual generator, load, grid and battery power from the inverter | PV | private |
| **Ochsner** | its own, to be defined | heat pump state and control | reports; probably PV | private |

**The portal client is the add-on that changes the edge most.** It is also the one that must be most
careful about the offline rule.

**It comes in two steps** ([ADR-0016](adr/0016-accounts-and-api-keys.md)). **Step one is the lower
half of the diagram only:** the edge fetches its sites' reports with an API key of its owner's
account and adds the station dataset locally — the station enriches the DWD data, and nothing
leaves the house. **Step two adds the upper half:** the station's observations are pushed into the
owner's profile on the portal. That requires a device linked to exactly one site and a key linked
to that device, so the portal takes the site from the key and never from the request.

```mermaid
sequenceDiagram
    participant S as Station (rtl_433)
    participant E as Edge kernel
    participant R as repository.file
    participant P as Portal client
    participant B as Portal

    S->>E: observation (every ~16 s)
    E->>R: append to the station dataset
    E-->>P: ObservationForwarder.offer(value)
    P->>P: queue on disk
    P->>B: POST /api/v1/sites/{id}/observations (batched, every minute)
    alt portal unreachable
        P->>P: keep the queue, retry with backoff
    end
    loop every product's cadence
        P->>B: GET /api/v1/sites/{id}/report (conditional)
        B-->>P: datasets per product
        P->>E: WeatherDataSink.replace(site, dataset) per product
        E->>R: write, archive the superseded dataset
    end
```

Two things to note. The forwarder is *offered* a value and may decline or buffer; the kernel never
waits on it. And the fetched datasets enter through the same `WeatherDataSink` the DWD providers use
on the portal — the edge does not know that the portal exists, it knows that datasets arrive.

**Push transport (step two).** HTTP first, because it is the same API the web app uses and needs no broker on
the edge. MQTT as a second `ObservationForwarder` implementation for installations that already run
a broker; the portal then consumes the topic. Both carry the same payload: a `SourceDataset` partial
in the Fennec JSON codec, which is the report's own wire format.

## The portal

The portal is the kernel plus what a multi-user server needs:

| Bundle | Role on the portal |
| --- | --- |
| kernel bundles except `provider.ecowitt` | as on the edge; `repository.file` keeps the reports here too ([ADR-0016](adr/0016-accounts-and-api-keys.md)) |
| `ingest`, `transport`, `grib2`, `provider.dwd.*` | the DWD pipeline, subset-on-ingest over every registered site ([ADR-0010](adr/0010-subset-on-ingest.md)) |
| `repository.persistence` (new) | Fennec Persistence — the backend [ADR-0004](adr/0004-persistence-index-split.md) left open, now needed. PostgreSQL for what accounts own ([ADR-0016](adr/0016-accounts-and-api-keys.md)); the reports stay in files for now, MongoDB if they ever move |
| `tenant` (new) | accounts (Keycloak subjects), their sites, API keys and — step two — devices, in PostgreSQL with coordinates and key material encrypted in the column; `SiteRegistry` becomes tenant-scoped |
| `rest` | the same API as on the edge, behind authentication (Keycloak token or API key); in step two plus the observations endpoint |
| `runtime.portal` | Configurator defaults and the bndrun |

In step two, station observations that edges push arrive through the same `WeatherDataSink.append` as on the edge
and land in the site's station dataset. If the solar or another OSS enricher is installed on the
portal, the report the edge fetches already carries it — enrichment is the same bundle in both
places, so results cannot drift.

**What the portal does not do:** it does not run private add-ons. PV, Fronius and Ochsner compute on
the edge, against the edge's local report. The portal serves weather; the energy side of the house
stays in the house.

## Bundle matrix

| Bundle | Portal | Edge | Repo |
| --- | --- | --- | --- |
| model, api, core | ✓ | ✓ | OSS |
| repository.file | ✓ | ✓ | OSS |
| repository.persistence *(new)* | ✓ | — | OSS |
| tenant *(new)* | ✓ | — | OSS |
| ingest, transport, grib2, ucar.netcdf, provider.dwd.* | ✓ | — | OSS |
| provider.ecowitt | — | ✓ | OSS |
| portal.client *(new)* | — | add-on | OSS |
| solar | add-on | add-on | OSS |
| outlook | ✓ | ✓ | OSS |
| rest *(new)*, web app | ✓ | ✓ | OSS |
| runtime.portal, runtime.edge *(new)* | ✓ | ✓ | OSS |
| pv, pv.fronius | — | add-on | private |
| ochsner *(new)* | — | add-on | private |
| the house's edge bndrun with private add-ons | — | ✓ | private |

`runtime.remote` and the DDSR arrangement go away with the HTTP API; see "What changes in the code".

## The Raspberry Pi as a constraint

The edge has to run on a Pi 4 or 5 with 4 GB, from an SD card, next to rtl_433. That bounds the
kernel (`QR-8`, `QR-9`, `QR-12`):

- **Heap target 256 MB** for kernel plus OSS add-ons. No GRIB, no NetCDF, no Lucene on the edge; the
  station dataset for a day is a few thousand values.
- **Writes are small and append-mostly.** XMI per site is fine; the archive rotates by age (`M-10`
  applies here with a short default, days not months).
- **Start-up without the network.** No bundle may block activation on a remote call. The portal
  client resolves its site ids from its own configuration, not from the portal.
- **ARM64 only.** The UCAR wrap carries native-free Java, so nothing else in the workspace is
  platform-specific; the edge bndrun is exported once and runs on x86 for development.
- **The web app is served from the edge**, so it is built into a bundle as static resources, not
  deployed separately.

## What changes in the code

Concrete, in the order that unblocks the rest:

1. **`core` drops `solar` from its buildpath.** `SolarDatasets` becomes `org.gecko.weather.solar`'s
   `ReportEnricher`; `ReportAssembler` runs the enrichers it finds. Behaviour on the portal is
   unchanged because solar is installed there.
2. **`api` gains the add-on contracts** of [ADR-0014](adr/0014-addon-extension-points.md):
   `ReportEnricher`, `ObservationForwarder`, and the existing `WeatherDataSink` is documented as the
   inbound point for everything, including fetched reports.
3. **`rest` is built**, un-deferring [ADR-0008](adr/0008-rest-api-design.md). The outlook page moves
   from the DDSR remote service to `/api/v1`; `runtime.remote` is deleted. The outlook model stays —
   it is the page's view and becomes a REST representation.
4. **Staleness on read** in `core`: `DEGRADED` past `expectedRefresh`, the note says by how much.
5. **`runtime.edge`** with its bndrun, resolved against Maven Central only; **`runtime.portal`** with
   `repository.persistence` and `tenant` follow.
6. **`portal.client`** as the first add-on that crosses the network, with the queue on disk.

The private workspace then holds `pv`, `pv.fronius`, `ochsner` and the bndrun of the house, resolving
the kernel from Maven Central and the private bundles from the Nexus
([ADR-0015](adr/0015-repository-split.md)).

## Open points

| ID | Question | Depends on |
| --- | --- | --- |
| `Q-K` | ~~Device identity: one token per edge, or per site?~~ Answered by [ADR-0016](adr/0016-accounts-and-api-keys.md): step one has no device, a key acts for its account; step two links a key to one device and the device to one site. | — |
| `Q-L` | ~~Whether the portal stores pushed observations durably at all.~~ Answered by [ADR-0016](adr/0016-accounts-and-api-keys.md): not in step one; in step two they are stored in the owner's profile. How long is open there. | — |
| `Q-M` | MQTT: own broker on the portal, or bring-your-own only. | first MQTT installation |
| `Q-N` | How the web app knows which mode it is in — probe `/api/v1` for an authentication challenge, or a build-time flag. | `rest` design |
