# ADR-0016: People sign in through Keycloak; an edge reads with an API key of its owner's account

- **Status:** Proposed
- **Date:** 2026-11-10
- **Deciders:** sign-off pending
- **Supersedes:** —

## Context

[11-edge-and-addons.md](../11-edge-and-addons.md) names two deployables that talk to each other: the
portal on our server and the edge on a Raspberry Pi in the house. It leaves open who may talk to the
portal and as whom — `QR-10` and `Q-A` have been open since the requirements, `Q-K` (device identity)
and `Q-L` (does the portal store station observations) since the edge revision. It also leaves the
portal's store open ("Mongo or EclipseLink", [ADR-0004](0004-persistence-index-split.md)).

What is wanted:

- **Anyone can register.** A user signs up, maintains their own sites, and looks at them in the web
  app — the page `ui/outlook` shows today, behind a login.
- **The same account connects an edge.** The framework on the Raspberry asks the portal for the
  weather report of a site and gets it because it acts for that account. **The main use case, and
  the first step, is that the station's measurements enrich the DWD data on the edge**, locally.
- **Every user runs their own edge**, so connecting one must be something a user does alone, in the
  portal, without an administrator.
- **Later, a station may upload** its measurements into its owner's profile on the portal. Then a
  measurement must be attributable beyond doubt: it may never be linked to the wrong site.

Two kinds of caller follow from that, and they are not alike. A person has a browser, can be sent
through a login page and expects registration, password reset and e-mail verification. An edge has a
configuration file, no browser, and must start without the network. The tension is how much identity
machinery the second one deserves: a Keycloak client per device is the textbook machine-to-machine
answer and is more than a weather report warrants.

What the portal then holds about a user is little, and part of it is sensitive: a site's coordinates
are, in practice, a home address, and an API key is a credential.

## Decision

**Keycloak authenticates people. The portal itself issues and checks API keys for edges. A key acts
for the account that created it. Accounts' data lives in PostgreSQL through Fennec Persistence, with
coordinates and key material encrypted in the column.**

### People

- One Keycloak realm with **self-registration** enabled; registration, login, password reset and
  e-mail verification are Keycloak's, not ours.
- One client for the web app, public, Authorization Code with PKCE. The portal's `rest` bundle is the
  resource server: it validates the access token (signature, issuer, audience, expiry) and reads the
  roles from it.
- A user's identity in the portal is the token's `sub`. The `tenant` of
  [11-edge-and-addons.md](../11-edge-and-addons.md) is, for now, exactly one user.

### API keys

- A signed-in user creates an **API key** in the portal, with a name of their choosing ("Raspberry
  Keller"). A user may hold several keys and revokes each on its own; the portal lists name,
  creation, expiry and last use.
- **Every key has an expiry date, and the date is inside the key.** The key is one sealed value:
  key id, expiry and 256 bits of randomness, encrypted and authenticated (AES-GCM) with a secret of
  the portal, behind a recognisable prefix (`gw_…`). The portal opens the key, and rejects an expired
  one before it looks anything up.
- **A key that should not expire gets a date so far ahead that it does not matter.** There is no
  second kind of key and no "no expiry" flag.
- The expiry cannot be changed afterwards — it is part of the key. Extending means creating a new
  key; the old one runs out or is revoked.
- The key is **shown once**. To the edge it is opaque: it carries it in its configuration
  (Configurator JSON, overridable from the environment, as `runtime.remote` does today) and sends it
  in a request header — never in the URL — over HTTPS only.
- **Expired and revoked are told apart from wrong.** All three answer 401 as RFC 9457 problem
  details; the problem type says which. An edge whose key has expired keeps its last report — the
  offline rule of [11-edge-and-addons.md](../11-edge-and-addons.md) — and says in its own UI why
  nothing is refreshed.
- Requests are **rate-limited per key**.

### Step one: the edge reads

- **A key reads reports and nothing else.** `GET /api/v1/sites/{id}/report`
  ([ADR-0008](0008-rest-api-design.md)) with a key resolves the key to its account and answers when
  the site belongs to that account. A key cannot create or change sites, cannot create keys, and
  cannot write data.
- A key may be **restricted to some of the account's sites**; unrestricted, it reads all of them.
- **The station's data stays in the house.** On the edge the fetched datasets enter through
  `WeatherDataSink` as [ADR-0014](0014-addon-extension-points.md) describes, and the station dataset
  is added locally. The portal has no observations endpoint and stores no measurements.

### Step two, when wanted: a station uploads

Not built in the first step; decided now so that step one does not block it.

- A **device** is a station at a site: it belongs to one account and is linked to **exactly one
  site** of that account.
- A **key is linked to one device**. Such a key may, in addition to reading, write observations —
  for that device's site and no other.
- **The site is taken from the key, not from the request.** A key says which device, the device says
  which site; an upload naming another site is refused. That is the guarantee that station data is
  never attached to the wrong site.
- Uploaded observations land in the site's station dataset through `WeatherDataSink.append`, with
  `Origin.LOCAL_STATION` — the path [11-edge-and-addons.md](../11-edge-and-addons.md) describes for
  the `ObservationForwarder`.

Until then a key has no device and cannot write.

### Roles and rules

| Role | May |
| --- | --- |
| `weather-user` | maintain own sites, own API keys and — in step two — own devices; read own reports |
| `weather-admin` | see and lock all users, sites, keys and devices; set quotas |

Both are roles of the Keycloak realm; every registered user gets `weather-user`. An API key is not a
role — it is a narrowed access in its owner's name.

- **Ownership is checked, not granted.** A site has exactly one owner; every access compares the
  owner with the caller, whether the caller arrived with a token or a key. Sites are not shared
  between accounts.
- **Sites per user are capped.** Each registered site costs ingest work
  ([ADR-0010](0010-subset-on-ingest.md)), and registration is open. The cap is a default an
  administrator can raise per user.

### One seam for both

Authentication ends in one internal contract: a request yields a **caller** — account, roles, the
sites it may read and, in step two, the one site it may write. The token path and the key path both
produce it; resources and the tenant-scoped `SiteRegistry` only ever see the caller. A further
credential type is a third implementation of that contract, not a change to the API.

### Where it is stored

- **PostgreSQL through Fennec Persistence** for what accounts own: sites, API keys, devices. This is
  the `tenant` bundle's store and settles, for this data, the backend
  [ADR-0004](0004-persistence-index-split.md) left open.
- **The weather reports do not go into the database.** On the portal they stay where they are today,
  in files (`repository.file`). Should they move into a database later, the candidate is MongoDB
  rather than PostgreSQL — a report is a document, large and replaced as a whole.
- **Coordinates are encrypted in the column**, by a persistence converter, the way
  `dim-timetracking` does it (`biz.dim.tt.persistence.scoped.crypto`): an AES-GCM `TypeConverter`
  bound to attributes by an `EORMMappingCustomizer` from configuration (`Entity.attribute=converter`).
  The model is not changed for it; which attributes are encrypted is a configuration of the portal.
  **The encryption is reversible**: the converter decrypts on read, so the portal works with the
  real coordinates — for the ingest, the report, the web app — and only the stored column is
  ciphertext.
- **The converter is cloned into this workspace** from `dim-timetracking` — the three classes, as a
  bundle of its own — rather than waiting for a shared home.
- **API keys are stored through the same converter.** A row carries the key id in clear — it is the
  lookup, because the ciphertext differs on every write and cannot be searched — and, encrypted, a
  digest of the key's random part. The portal opens the presented key, finds the row by id, checks
  revocation and compares the digest in constant time.
- **Two secrets, both from configuration, neither with a usable default:** the one that seals API
  keys and the one that encrypts columns. They are different keys for different jobs.

## Consequences

### Positive

- **`QR-10` and `Q-A` are decided**: the service authenticates its consumers itself, people through
  Keycloak, machines through keys.
- **Connecting an edge is self-service.** Create a key, put it in the box's configuration, done — no
  administrator, no Keycloak console.
- **No password on the Raspberry.** What sits on the SD card can read weather reports of a few sites
  and can be revoked without touching the account.
- **In step one the portal holds no measurements from the house.**
- **A copy of the database gives away neither addresses nor credentials.** Coordinates and key
  digests are ciphertext without the column secret; and even with it, a digest is not a key.
- **An expired key costs no database access**, and a key cannot be made to live longer by changing a
  row.
- **The edge stays startable offline.** A key needs no token endpoint to be reachable before the
  first request.
- **Step two needs no new credential.** The upload uses the key the edge already has; what is added
  is the device and its link.

### Costs accepted

- **A key is a bearer secret.** Whoever reads it off the SD card or out of a log can use it until it
  is revoked or expires. Read-only scope, optional site restriction, expiry and the rate limit bound
  the damage; they do not prevent it.
- **The edge cannot see when its key expires, and that is accepted.** The key is sealed, so the box
  learns of the expiry when it is refused. The portal shows the date; the box reports the refusal.
- **An expiry cannot be extended**, also accepted: a longer life is a new key.
- **A far-future expiry is a key that never expires**, in everything but name. Revocation is then
  the only way to end it, and nothing reminds anyone.
- **Encrypted coordinates cannot be queried.** No "sites within this box" in SQL; the ingest reads
  all sites and decides in memory which grid cells it needs. Fine for thousands of sites, a design
  limit beyond that.
- **Two secrets to operate.** Losing the column secret loses every site's position; losing the
  sealing secret invalidates every key. Both need a place outside the database, a backup and a
  rotation procedure — the converter's `enc:v1:` marker allows a second version, the procedure does
  not exist yet.
- **Key management is ours**, not Keycloak's: sealing, expiry, revocation, last-use bookkeeping, the
  rate limit, the UI for all of it. It is small, and it is security code that has to be right.
- **The converter exists twice.** A clone drifts from its origin: a fix in `dim-timetracking` does
  not arrive here by itself, and the reverse. Its default key in the source does not come along.
- **Reports and accounts live in two stores** on the portal, files and PostgreSQL, with two backup
  procedures; a third (MongoDB) if the reports move.
- **Two authentication paths to test**, and one rule — ownership — that must hold on both.
- **Keycloak and PostgreSQL become operational dependencies of the portal**: a realm and a database
  to configure, back up and upgrade. Edges are unaffected by an outage of the login, people are not.
- **In step one the portal is no backup of the station.** A dead SD card loses the house's
  measurements.
- **Step two makes the key a write credential and the portal a store of the house's data.** The
  device link bounds what a stolen key can write to one site; it can still write nonsense there.

## Alternatives considered

| Alternative | Why not |
| --- | --- |
| **A Keycloak client per edge, client credentials** | The textbook machine-to-machine answer, and per-device revocation comes free. Rejected as too heavy: the portal would create clients through the Keycloak admin API for every box, and the edge would need the token endpoint before its first request — for a credential that reads a weather report. |
| **Device authorization flow (the box shows a code, the user confirms in a browser)** | Pleasant to set up, but leaves a long-lived user token on the box and makes revoking one box among several awkward. Can be added later as a way to *obtain* a key. |
| **Key pair, signed requests (Ed25519; the user registers the public key)** | The secret never leaves the box and a recorded request cannot be replayed. It does not help in the likeliest case — the SD card is taken, and the private key with it — and costs signature checking, replay protection and a clumsier setup. Worth revisiting with step two, when a key may write; the caller seam keeps it open. |
| **Mutual TLS with client certificates** | Strongest, and needs a certificate authority, renewal and a reverse proxy that passes client certificates through. Out of proportion for a house product. |
| **HMAC-signed requests with a shared secret** | The secret is not transmitted, but the portal must be able to recover it to verify — the stored value is then the credential itself. |
| **The user's password on the edge** | One secret for everything, not revocable per box, and it sits on an SD card. |
| **Accounts in the portal itself, no Keycloak** | Registration, password reset, e-mail verification and their failure modes would be ours to build and keep safe. Keycloak does exactly this and is already in use around the Fennec stack. |
| **Expiry only as a column, optional** | The first draft. A key without the date inside needs the database to be judged at all, and "optional" makes two kinds of key. One kind, with the date sealed in, is simpler to reason about. |
| **Expiry readable in the key (signed, not encrypted)** | The edge could warn before its key runs out. Rejected in favour of an opaque key that tells its holder nothing; the box not knowing is accepted. |
| **The reports in PostgreSQL beside the accounts** | One store instead of two. A report is a large document replaced as a whole, not rows to join; files serve it today, and a document store would fit better than a relational one if that changes. |
| **The converter contributed to Fennec Persistence first** | The right home eventually, one implementation for both projects. It would put a release of another project in front of the first login; a clone is there today. |
| **The API key itself encrypted in the column, recoverable** | The portal could show a key again. That is the reason not to: whoever holds database and column secret would hold every credential. A digest under the same converter verifies as well and cannot be turned back. |
| **Coordinates as an encrypted type in the model (`EncryptedString`-style)** | What `dim-timetracking` does for free text. It would put the portal's storage concern into the model the edge shares; binding by configuration keeps the model as it is. |
| **Upload in step one** | It is the variant that needs the device, its link and a write scope before anything works. Reading alone delivers the main use case. |

## Open points

- **Whether and when the reports move into MongoDB.** Not needed now; it is
  [ADR-0004](0004-persistence-index-split.md)'s question and would be its own decision.
- **Moving the converter to Fennec Persistence** once it has proven itself in two projects, so the
  clone can go.
- **Rotation of the two secrets**, as a procedure.
- **Step two in detail**: whether a device may move to another site and what happens to its
  history; one key per device or several; whether the portal keeps uploaded observations
  indefinitely.
- **The default cap of sites per user**, and whether an unverified e-mail address may register sites
  at all.
- **Whether an operations role** (ingest and provider status without access to users' data) is wanted
  beside `weather-admin`. Left out until someone other than the administrator operates the portal.
- **Token validation on the portal**: `org.eclipse.fennec.services.security.jwt` and `.oauth` in
  emf.services and `biz.dim.tt.security.jwt` in `dim-timetracking` are candidates; none has been
  evaluated for this workspace.
- **`Q-N`** (how the web app knows whether it talks to an edge or the portal) is unchanged and now
  concrete: the portal answers with an authentication challenge, the edge does not.

Not open, decided against for now: reminder e-mails before a key expires, telling the edge about the
expiry in advance, and sharing a site with another account.
