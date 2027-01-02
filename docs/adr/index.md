# Architecture Decision Records

One file per decision. Copy [0000-template.md](0000-template.md) to start a new one.

## Rules

- Numbering is sequential and never reused.
- **`Proposed` means editable.** An ADR is a proposal until the deciders have signed it off, and a
  proposal is revised in place — including its decision. Nothing is binding because it is written
  down; it becomes binding when someone decides it. The `Deciders` line reads `sign-off pending`
  until then.
- **From `Accepted` onward an ADR is immutable.** Changing an accepted decision means a new ADR with
  `Supersedes: ADR-XXXX`, and editing the old one's status line to `Superseded by ADR-YYYY` — that
  status line is then the only permitted edit.
- Every ADR names its costs. An ADR whose consequences are all positive has not been thought through.
- Reference as-is findings by ID (`F-n`, see [../04-architecture-current.md](../04-architecture-current.md))
  and requirements by ID (`DEV-n`, `INT-n`, `OPS-n`, `QR-n`, see
  [../03-requirements.md](../03-requirements.md)) instead of restating the analysis.

## Index

| ADR | Decision | Status | Key cost accepted |
| --- | --- | --- | --- |
| [0001](0001-greenfield-new-repository.md) | Rebuild greenfield on a new branch | Proposed | Old code one checkout away; no incremental safety net; branch-level release config |
| [0002](0002-emf-as-core-model.md) | EMF/Ecore as core model, on the **Eclipse Fennec** stack | Proposed | Ecore edits need tooling; the Lucene integration is now ours; most of Fennec is pre-1.0 |
| [0003](0003-provider-spi.md) | Provider SPI with transport separated from decoding, streaming sink | Proposed | More interfaces than a monolithic fetcher; two very different decoder effort classes behind one interface |
| [0004](0004-persistence-index-split.md) | Durable repository, separate rebuildable Lucene index | Proposed | Data written twice; rebuild path must be tested; **backend still open** |
| [0005](0005-provider-neutral-model.md) | Provider-neutral model with canonical measurement kinds | Proposed | Vocabulary must be curated; adding a quantity is a core release; **declarative mechanism still open** |
| [0006](0006-java-baseline-toolchain.md) | Java 25 (was 21), bnd 7.4, OSGi R8 | Proposed | Diverges from Java 17 / bnd 7.0.0; runs a bnd **snapshot** until 7.4.0 ships |
| [0007](0007-ingest-and-scheduling.md) | Ingest runtime with conditional GET, retry, per-provider isolation | Accepted | Ingest becomes a component with its own state, not a cron method |
| [0008](0008-rest-api-design.md) | Versioned, OpenAPI-first REST API with RFC 9457 errors | Proposed | Version segment must be honoured; no compatibility layer; timestep grouping stays hand-written |
| [0009](0009-site-as-central-entity.md) | The site is the central entity, not the station | Accepted | Sites are state that must be stored, resolved and maintained |
| [0010](0010-subset-on-ingest.md) | Subset-on-ingest for gridded products | Accepted | **Irreversible**: a site added later has no history |
| [0011](0011-lineage-and-uncertainty.md) | Lineage and uncertainty as first-class model concepts | Accepted | Every value is heavier; responses are more verbose |
| [0012](0012-fusion-and-supersession.md) | Configurable fusion, supersession instead of overwrite | Superseded by 0013 | — |
| [0013](0013-values-per-source.md) | Values kept per source, no service-side fusion; consumers combine | Accepted | Every consumer aligns sources itself; report carries all sources' values |
| [0014](0014-addon-extension-points.md) | Kernel exports extension points; solar, PV, meters **and the portal** are add-ons | Proposed | Three more baselined contracts; enricher ordering and recompute are the kernel's problem |
| [0015](0015-repository-split.md) | Open workspace for weather, private workspace for the house's add-ons | Proposed | Two workspaces to keep aligned; private add-ons untestable in the open workspace |
| [0016](0016-accounts-and-api-keys.md) | Keycloak for people, API keys of the owner's account for edges, expiry sealed into the key; accounts' data in PostgreSQL with coordinates and keys encrypted; edges read first, stations upload second | Proposed | A key is a bearer secret; two secrets to operate; encrypted coordinates cannot be queried |
| [0017](0017-portal-access-and-companion.md) | Users and accesses belong to the IWOMS portal; the companion reads its owner's sites over DDSR, dataset by dataset | Proposed | No access without the portal's identity provider; a locked access reads on until its token expires |

## Decision dependencies

```mermaid
graph LR
    A9["0009<br/>site central"] --> A10["0010<br/>subset-on-ingest"]
    A9 --> A13["0013<br/>values per source"]
    A11["0011<br/>lineage"] --> A13
    A10 --> A11
    A5["0005<br/>canonical kinds"] --> A11
    A2["0002<br/>EMF"] --> A5
    A3["0003<br/>provider SPI"] --> A10
    A4["0004<br/>repo/index split"] --> A13
    A1["0001<br/>greenfield"] --> A2
    A1 --> A6["0006<br/>toolchain"]
    A3 --> A7["0007<br/>ingest"]
    A5 --> A8["0008<br/>REST"]
    A13 --> A14["0014<br/>extension points"]
    A8 --> A14
    A14 --> A15["0015<br/>repository split"]
    A8 --> A16["0016<br/>accounts, API keys"]
    A14 --> A16
    A4 --> A16
    A16 --> A17["0017<br/>portal, companion"]
```

`0009` and `0011` are the load-bearing ones: everything about accuracy follows from the site being the
subject, and everything about trust follows from values carrying their origin. Both are also the
hardest to retrofit, which is why they are decided first and implemented in the MVP.

## Revision 2026-11-10 — who may ask the portal

`0016` settles `QR-10`: people register and sign in through Keycloak and maintain their own sites; an
edge reads its owner's reports with an API key the owner created in the portal, with the expiry
sealed into the key. What accounts own goes to PostgreSQL through Fennec Persistence, coordinates and
key material encrypted in the column. **Two steps:** first the edge only reads and the station
enriches the DWD data locally; later a station may upload, which needs a device linked to one site
and a key linked to that device (`Q-K`, `Q-L`). [../11-edge-and-addons.md](../11-edge-and-addons.md),
`0014` and `0015` are amended to say so.

## Revision 2026-10-22 — the edge is the product

The deployment picture was settled: a box in the house that shows its own station with no account and
no network is the product; forecasts from a portal, solar geometry, PV, the inverter and a heat pump
are add-ons that install into it. `0014` names the extension points this needs and moves solar out of
the kernel; `0015` splits the private add-ons into their own workspace. `0008` stops being deferred —
the web app and the edge-to-portal traffic need the HTTP API. The topology is in
[../11-edge-and-addons.md](../11-edge-and-addons.md).

## Revision 2026-10-03 — a weather backend, not an energy service

The purpose was re-stated: Gecko Weather is a **weather backend**; energy optimisation is one consumer
and PV computation an add-on module. `0012` fell with that framing — it put source fusion into the
service on the assumption that one merged value serves everyone. `0013` supersedes it: values stay per
source, consumers combine. `0009`, `0010` and `0011` are untouched; they were always about the site and
about provenance, not about energy.

The model `0011` sketched now exists: `org.gecko.weather.model`, specified in
[../10-model.md](../10-model.md).

## Revision 2026-07-29 — Eclipse Fennec

The technology stack changed after the kickoff: many Gecko projects have been donated to the Eclipse
Foundation and continue as **Eclipse Fennec**. `0001`, `0002`, `0004`, `0005` and `0006` were revised to
record what was actually decided and set up; they are back to `Proposed` because none of these have
been signed off.

**On versions.** `emf.osgi` has releases up to 1.0.2, but the workspace runs **1.1.0-SNAPSHOT**,
because 1.1 is where the metadata mechanism lives (`0005`) and it replaces the separate
`fennecEMFMetadata` library outright. The other Fennec libraries still pin `emf.osgi` 0.1.2 in their own
indexes, so several versions sit in the repository pool; upstream is aligning that in the next snapshot
round. Whether that ever becomes `F-13` depends on the resolve, which cannot be tested before the first
bundle and bndrun exist — tracked as a risk in `0002`, not asserted as a defect.

The remaining open item for `0005` is therefore not availability but `DEV-5`, which names Ecore
annotations as the mechanism.

All seven stack-affected ADRs are now revised: `0001`–`0006` and `0008`. `0007`, `0009`–`0012` are
untouched by the stack change and still read as written at the kickoff.

Still unrevised and still naming Gecko bundles throughout: `05-architecture-target.md` and
`07-migration.md`. `06-redesign-plan.md` also predates all of this — its increment 0.1 says "new
repository", 0.6 carries the naming question that `0001` has since closed, and 1.3 treats a file-based
repository as settled where `0004` reopened it.
