# ADR-0015: One open workspace for weather, one private workspace for the house

- **Status:** Proposed
- **Date:** 2026-10-22
- **Deciders:** sign-off pending
- **Supersedes:** —

## Context

The `sunorcloud` branch of `geckoprojects-org/org.gecko.weather` ([ADR-0001](0001-greenfield-new-repository.md))
holds everything today: the weather kernel, the DWD providers, the Ecowitt provider, solar, and also
`org.gecko.weather.pv` with `org.gecko.weather.pv.fronius`. The weather parts are meant to be open
source under `org.geckoprojects.weather` on Maven Central (`DEV-14`). The PV computation with shading,
the Fronius reader and a future Ochsner heat-pump integration are not — they are the house's energy
side and belong to the data-in-motion / hans organisation on GitHub, released to our Nexus only.

With [ADR-0014](0014-addon-extension-points.md) the private parts attach through published
extension points, so they *can* live elsewhere. The remaining questions are how many repositories,
which one owns the deployments, and how the release chain works for each. The CI shape is given:
every workspace follows `fennec-gdpr` — a bnd workspace driven by Gradle, a `Jenkinsfile` that builds
branches, publishes `snapshot` to the Nexus snapshot repository and promotes `main` to the Nexus
release repository and from there to Maven Central.

## Decision

**Two workspaces, two GitHub organisations, one release chain.**

| Workspace | Organisation | Contains | Publishes to |
| --- | --- | --- | --- |
| `org.gecko.weather` | `geckoprojects-org` | model, api, core, repository.file, repository.persistence, tenant, ingest, transport, grib2, ucar wraps, all `provider.dwd.*`, `provider.ecowitt`, solar, outlook, portal.client, rest, the web app, `runtime.edge`, `runtime.portal` | Nexus, then Maven Central as `org.geckoprojects.weather` |
| `weather-house` *(working name)* | `datainmotion` or `hans` | pv, pv.fronius, ochsner, the house's edge bndrun with every add-on resolved | Nexus only |

Rules:

- **The open workspace is complete in itself.** Both `runtime.edge` and `runtime.portal` build and
  run from it; the station-only edge and the portal are open-source products. Nothing in the open
  workspace references the private one.
- **The private workspace resolves the kernel from Maven Central**, or from the Nexus snapshot
  repository while developing against an unreleased API, and its own bundles from its build. Its
  bndrun is the one that actually runs in the house.
- **The private workspace mirrors the open one's build**: same `cnf`, same Gradle driver, same
  `Jenkinsfile` minus the Maven Central stage. `maven_group_id` is a `de.datainmotion.*` or
  `org.hans.*` coordinate, not `org.geckoprojects.*`.
- **`pv` and `pv.fronius` move out now.** They have no test dependency on anything but `api`, `model`
  and `solar`, all of which are published, and their `bnd.bnd` already declares them consumers, not
  parts of the service. The `WeatherOutlook` and `PvForecast` remote services they export today go
  with the DDSR arrangement; both become enrichers and REST representations.
- **Versioning across the boundary is bnd baselining** (`DEV-8`): the open workspace bumps `api`
  package versions on every contract change, and the private one declares the ranges it was built
  against. A private add-on that no longer resolves against a new kernel is a signal, not an accident.

## Consequences

### Positive

- **The open source claim is honest.** Everything under `org.geckoprojects.weather` builds, runs and
  is useful without anything private.
- **Private code stays private without ceremony.** No licence headers to juggle per bundle, no
  `.licenserc.yaml` exceptions, no filtered publish.
- **The house's deployment is one bndrun in one repository**, with the exact kernel version pinned
  by the resolve. Reproducing the box is a checkout and an export.
- **The release chain is the one the team already operates** for Fennec; nothing new to learn or
  maintain in Jenkins.

### Costs accepted

- **Two workspaces to keep aligned.** A kernel change that a private add-on needs now means a
  snapshot publish and a resolve in the second workspace before it can be tried. During the
  extraction of `ReportEnricher` this will be felt daily; a local Maven repository (`-Dmaven.repo.local`,
  as the `Jenkinsfile` already does) shortens the loop but does not remove it.
- **Two CI pipelines, two Nexus credentials, two sets of branch rules.** Copied from `fennec-gdpr`,
  so cheap to set up, but drift between them has to be watched.
- **Private add-ons cannot be tested in the open workspace's integration tests.** The open workspace
  needs its own trivial `ReportEnricher` and `ObservationForwarder` fixtures to prove the extension
  points; the real ones are tested in the private workspace against a released kernel.
- **The outlook UI's PV panel moves.** If the web app is open source and the PV data is private, the
  PV panel is either a generic "computed datasets" panel in the open app or a private UI bundle that
  the house's bndrun adds. The first is simpler and is the default; the model of
  [ADR-0013](0013-values-per-source.md) supports it because a PV dataset is just another
  `SourceDataset`.

## Alternatives considered

| Alternative | Why not |
| --- | --- |
| **One repository, private bundles excluded from publish** | Publishes a workspace that does not build for anyone else, and makes the licence boundary a Gradle filter that nobody sees in the tree. |
| **Three repositories: kernel, portal, house** | The portal is kernel plus four bundles and shares the web app; a third pipeline buys a boundary that nothing in the code needs. Can be split later if the portal grows its own team. |
| **Private add-ons as a Git submodule of the open workspace** | Makes the open workspace incomplete without the submodule and leaks the private repository's existence and coordinates into the open one. |
| **Keep PV in the open workspace, only Fronius and Ochsner private** | PV with shading is the part the house actually values; the model is open ([ADR-0013](0013-values-per-source.md) lets a PV dataset be plain data), the computation is not. |

## Open points

- The private workspace's name and group id (`weather-house`, `de.datainmotion.weather`?), and
  whether it sits under `datainmotion` or `hans`.
- ~~`Q-K`: device identity~~ — answered by [ADR-0016](0016-accounts-and-api-keys.md): the house's
  bndrun configuration carries an API key of the owner's account, issued by the portal's `tenant`
  bundle.
- Whether the web app's open build should carry the generic "computed datasets" panel from the start
  or only once a private enricher exists.
