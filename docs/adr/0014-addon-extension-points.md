# ADR-0014: The kernel offers extension points; everything else is an add-on, including the portal

- **Status:** Proposed
- **Date:** 2026-10-22
- **Deciders:** sign-off pending
- **Supersedes:** —

## Context

[11-edge-and-addons.md](../11-edge-and-addons.md) describes a box in the house that must work with no
account and no network, showing its own weather station, and that grows by installing things:
forecasts from a portal, solar geometry, a PV forecast with shading, the inverter, a heat pump. Some of
those are open source, some are private ([ADR-0015](0015-repository-split.md)), and the private ones
must install into the open kernel without the kernel knowing them.

Today the kernel knows one of them. `org.gecko.weather.core` has `org.gecko.weather.solar` on its
buildpath and `ReportAssembler` computes the solar dataset directly. That was right when solar was
"core" ([overview.md](../overview.md), framing decisions) and the service was one process. It is wrong
once solar is one of five optional modules and the smallest useful deployment has none of them: the
kernel would carry a dependency it cannot satisfy, or solar would be mandatory on a box whose owner
wants to see their rain gauge.

The question is not whether to use OSGi services for this — the workspace already does, and
`WeatherDataSink` (`M-17`) is already the inbound point for a local station. The question is **which
points the kernel commits to**, because each one is a published contract under `DEV-8` baselining,
and **which side of each point the portal sits on**.

## Decision

**The kernel exports a small, named set of extension points in `org.gecko.weather.api`, and every
module that is not the kernel attaches through one of them. The portal is such a module.**

The points:

| Point | Direction | Who implements | Who calls |
| --- | --- | --- | --- |
| `WeatherDataSink` *(exists)* | data **into** the kernel | the kernel (`core`) | providers, the local station, **the portal client** delivering fetched datasets |
| `ReportEnricher` *(new)* | datasets **computed from** a report | solar, PV, anything that derives | the kernel, on report assembly and when a dataset changes |
| `ObservationForwarder` *(new)* | data **out of** the kernel | the portal client (HTTP) once stations upload — step two of [ADR-0016](0016-accounts-and-api-keys.md), not the first cut —, an MQTT publisher | the kernel, after each `append`, fire-and-forget |
| `WeatherService` *(exists)* | reading | the kernel | add-ons, `rest`, the shell |

Rules that make this hold:

- **The kernel depends on `model` and `api` only.** `core` loses `solar` from its buildpath; the
  solar dataset is produced by a `ReportEnricher` in `org.gecko.weather.solar`. The portal is reached
  only through `WeatherDataSink` and `ObservationForwarder` — the kernel has no notion of "remote".
- **Enrichers declare what they produce and what they need** (`provides()`, `requires()` as sets of
  `MeasurementKind`), so the kernel can order them and skip one whose inputs are absent instead of
  failing the report. A PV enricher that needs direct radiation runs when the portal has delivered it
  and stays silent otherwise.
- **Enrichers write datasets, not values into other datasets.** Each enricher's output is its own
  `SourceDataset` with `Origin.COMPUTED` and a `Derivation` naming its inputs
  ([ADR-0011](0011-lineage-and-uncertainty.md), [ADR-0013](0013-values-per-source.md)). Replacing it
  on recompute is dataset replacement like any other.
- **Forwarders may not block or fail the kernel.** `offer(siteId, value)` returns immediately; what
  the forwarder does with the value — queue on disk, batch, retry — is its own business.
- **A bndrun is the unit of composition.** Installing an add-on means resolving its bundles into the
  bndrun. No plugin registry, no marketplace, no runtime download; Configurator JSON in the add-on's
  own `runtime.*` bundle carries its defaults.

## Consequences

### Positive

- **The smallest edge is the kernel plus the station**, and it is a complete product.
- **Private add-ons install without a fork.** PV, Fronius and Ochsner resolve against released
  `api` and `model` from Maven Central and ship from the Nexus; the open kernel never sees them.
- **The portal becomes replaceable.** It is a `WeatherDataSink` writer and an `ObservationForwarder`
  target; a second backend, or none, is a configuration choice.
- **Enrichment runs identically on both sides.** Solar on the portal and solar on the edge are the
  same bundle registering the same enricher.
- **`DEV-1` becomes checkable one level up:** not only "no DWD in the core" but "no add-on in the
  core", as a buildpath assertion.

### Costs accepted

- **Three more published contracts to baseline.** `ReportEnricher` and `ObservationForwarder` are
  API from their first release; a change to them is a minor or major bump felt by every add-on.
- **Ordering and recompute are now the kernel's problem.** With enrichers depending on each other's
  output, the kernel needs a dependency pass and a rule for when to re-run (on which dataset change).
  A cycle between enrichers must be rejected at registration, not discovered at runtime.
- **Solar on the edge is a conscious install**, not a given. Documentation and the bndrun templates
  must make it the obvious default, or the first experience will lack sunrise and sunset.
- **A forwarder that queues on disk is state** on the edge beyond the repository — a second thing to
  back up, bound and document (`OPS-8`, `OPS-15`).

## Alternatives considered

| Alternative | Why not |
| --- | --- |
| **Keep solar in `core`, make only PV and the rest add-ons** | Solar is cheap and useful everywhere, so this is tempting. Rejected because it makes solar the one add-on with a different mechanism, and because the station-only edge is a real product that does not need it. |
| **One generic `Plugin` interface with lifecycle callbacks** | Says nothing about data flow; every plugin would reach into `WeatherService` and `WeatherDataSink` ad hoc, and the kernel could not order or skip them. The named points say what each module *is*. |
| **The portal as the kernel's peer, with the edge a thin client** | The user's requirement is the inverse: the edge must work alone. A thin client has nothing to show offline. |
| **Enrichers add values into the source datasets they derive from** | Breaks dataset replacement: a MOSMIX refresh would lose the solar values, or have to re-run enrichment inside the provider's write. Own datasets with `Derivation` keep replacement local. |
| **Remote Service Admin (DDSR) as the extension mechanism across the network** | Fits a service mesh, not a Pi that is offline most of the day. The forwarder and the portal client over plain HTTP need no broker and degrade to a queue. |

## Open points

- Whether `ReportEnricher` runs per site on every `WeatherDataSink` write or on a schedule. The first
  consumer (solar) is cheap enough for every write; PV with shading may not be. Decide when PV moves
  onto the edge.
- `Q-M`: MQTT as a second forwarder, and whether the portal runs a broker.
- Whether the kernel should expose a `HealthContributor` point for add-ons, so `OPS-3` covers a
  forwarder's queue depth and a client's last successful fetch. Probably yes; not in the first cut.
