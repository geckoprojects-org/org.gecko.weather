# ADR-0017: The IWOMS portal keeps users and accesses; the companion reads its owner's sites over DDSR

- **Status:** Proposed
- **Date:** 2026-12-28
- **Deciders:** sign-off pending; the points under "Decided" are Mark Hoffmann's, 2026-12-28
- **Supersedes:** — ; on approval it replaces the API key, the HTTP path and the account parts of
  [ADR-0016](0016-accounts-and-api-keys.md), which is still `Proposed` and is then revised in place

## Context

[ADR-0016](0016-accounts-and-api-keys.md) let the weather server issue and check API keys itself and
an edge read over HTTP. Since then the weather apps have a place to run: the **IWOMS portal**, which
has users, login, accesses and a DDSR registry already.

Words used here, because "portal" meant something else before:

| Word | Means | Before |
| --- | --- | --- |
| **Portal** | the IWOMS portal, on the PC and on the Pi | — |
| **Weather server** | our server app: DWD in, reports out | "portal" |
| **Companion** | our app on the Pi: fetched reports plus own station | "edge" |
| **Owner** | the portal user a site belongs to | "account" |
| **Access** | what a user creates to let a companion in: an account of its own at Keycloak | "API key" |

**Decided** (Mark Hoffmann):

1. A user maintains **coordinates**. The server recommends DWD stations for them, and the user may
   fix the station.
2. **Users and accesses are the portal's.** The weather server checks no API keys of its own. Each
   user creates accesses for themselves, as API key or certificate.
3. The companion has a **default connection** set up by the administrator for everybody, and
   connections of single users for themselves. Who has both sees the sites of both, duplicates once.
4. The remote service hands out the sites of the access's owner and no others.
5. The own station of a companion is seen by everybody on it. Each person can choose at which of
   their sites its measurements are shown.
6. A user has at most **10 sites**.
7. The companion shows a site's name, never the user of the weather server it comes from.
8. The roles come with the app's package and are registered when it is installed; nobody creates them
   by hand.

What measuring added: a site's whole report is **14.3 MB** of XMI (one site, four datasets, 25,910
values; 260 KB compressed on disk). The REST client of Fennec Services stops at 1 MB unless told
otherwise. Every value repeats its dataset's provenance; without that, one station's dataset is 1.9 MB
instead of 4.7.

## Decision

### Who is calling

- Every access is a Keycloak client of its own with a fixed claim **`portal_owner`**: the immutable id
  (`sub`) of the owning user. Tokens of people signed in at the server's web app carry it too.
- The weather server verifies tokens itself (issuer, audience `weather`, expiry) and reads the caller
  from that claim (`subject.claim=portal_owner`). A token without it is refused with 401. Nothing
  takes an owner as a parameter.
- Our code sees this through one small service, `Caller`, so that `api` and `core` stay free of
  Fennec Services and a test can stand in for it.

| Role | Who | May |
| --- | --- | --- |
| `weather-reader` | an access, with `service-consumer` for the registry | read its owner's sites and datasets |
| `weather-user` | a person signed in at the weather server | maintain own sites, see their forecast |
| a fixed role of the portal's own account, which nobody can grant | the portal | remove everything of an owner |

- **An access is good for the registry and the weather server only**: audiences `ddsr-broker` and
  `weather`, not the portal's own services. The portal has to change this; today every service account
  gets its audience too.
- The server's own account needs `service-consumer` beside `service-provider`: without it the broker
  drops the server after 60 s.
- `weather-reader` is given by the portal alone, when an access is created, and only to people who have
  `weather-user`.

### Contracts

Three remote services of our own, one for accesses and two for people, and one of the portal's.
`WeatherOutlook` stays as it is for a companion's web page; the server does not offer it.

```java
/** Role weather-reader. What a companion fetches. */
public interface SiteWeather {

	/** The caller's active sites, each with its station and those added to it. */
	List<Site> sites();

	/** Headers of what there is for one site: source, station, issuedAt, horizon. No values. */
	List<SourceDataset> datasets(String siteId) throws UnknownSiteException;

	/** One dataset. Provenance equal to the header is left out of the values. */
	SourceDataset dataset(String siteId, String providerId, String productId, String stationId)
			throws UnknownSiteException;
}

/** Role weather-user. Behind the page on which people maintain their sites. */
public interface SiteAdministration {

	List<Site> sites();

	/** Stations near these coordinates with distance, nearest first. Registers nothing. */
	List<StationBinding> propose(GeoPosition place, int max) throws SiteRefusedException;

	/** Name and position of wanted count. stationId may be empty: the nearest one is used. */
	Site create(Site wanted, String stationId) throws SiteRefusedException;

	Site rename(String siteId, String name) throws UnknownSiteException, SiteRefusedException;

	/** Empty stationId: back to the nearest one. */
	Site assignStation(String siteId, String stationId) throws UnknownSiteException, SiteRefusedException;

	/** A further station beside the one the site rests on, two at the most. */
	Site addStation(String siteId, String stationId) throws UnknownSiteException, SiteRefusedException;

	Site dropStation(String siteId, String stationId) throws UnknownSiteException;

	/** Places with a name like this, from a directory in the server. */
	List<Place> findPlaces(Place wanted, int max);

	void remove(String siteId) throws UnknownSiteException;
}

/** Role weather-user. WeatherOutlook for the caller's sites and no others: the page of a person. */
public interface OwnOutlook {

	SiteDirectory sites();

	Outlook outlook(String siteId) throws UnknownSiteException;
}
```

**Removing an owner is a contract of the portal**, not ours: one operation, the same for every app that
keeps data of users. Here it is `OwnerData.forget(ownerId)`, for the role `owner-data-eraser`, which
only the portal's own account has. An unknown owner is no error, and it may be repeated at any time;
the portal remembers whom it still has to remove where, and repeats until the app confirms. It calls
once more when the user's last token has run out, since that token could still create a site. The
portal's account carries its own id in `portal_owner`: the server refuses every token without the
claim, and loosening that for one service would loosen it for all.

- **People do not read `SiteWeather`.** Their page needs the outlook, not datasets of 1.9 MB, and
  `weather-reader` stays a role no person holds. Two names in `@RolesAllowed` would not have done:
  Fennec Services asks for all of them, not for one.
- **A foreign site and an unknown one get the same answer** (`UnknownSiteException`), so nobody learns
  which ids exist. It is declared on the methods, or the caller would be told a number only. Site ids are generated by the server.
- **What cannot be is refused with a reason** (`SiteRefusedException`): the message begins with a word a
  page can choose its text by, `NAME`, `POSITION`, `STATION`, `STATION_LIMIT`, `NOT_COVERED`, `LIMIT` or `NOT_READY`.
- **Places travel in the body** of a request, as model objects. Plain arguments travel in its address,
  and a gateway that logs addresses would log where people live. Names on renaming still do; the
  portal cuts its access logs at the question mark.
- **A site does not move.** Other coordinates are another site: its history belongs to the old place.
- **The server announces what is new** (2027-01-02, Mark Hoffmann): `SiteWeather.changes()` is a stream with the
  ids of the owner's sites that have new data, over REST as Server-Sent Events. It carries no data; the companion
  fetches as below. What was expected and not announced is asked for after 30 minutes, then ever more rarely. Without
  the stream, or with it switched off, the companion asks around the time the next issue is expected and once an hour.
  The access and the list of sites are checked every five minutes either way. Not an event of the registry: that would
  reach everybody who reads the registry, and say nothing about whose site it is.
- **The companion asks for headers first** and fetches a dataset only when `issuedAt` is newer than
  its own. With MOSMIX every six hours that is four fetches a day and site.
- **Only stations somebody wanted are handed out**, not the three nearest the server binds: the chosen
  one, without a choice the nearest, and up to two the owner has added to compare. In the model an
  added one is a binding of origin `MANUAL` with a rank above 0, so a companion that does not know of
  them still reads the site and rests on rank 0. Computed data (sun) is not sent; the companion computes it.
- **Places are found in the server itself** (`places`, a list from GeoNames): what people look for is
  asked nowhere outside, and the searched name travels in the body like coordinates do.
- **The model stays as it is**, but for `Place`, a name with its region and position. A contract can return lists; a header is a `SourceDataset` without
  values, a proposal a `StationBinding` with its distance.

### Weather server

| Bundle | Role | State |
| --- | --- | --- |
| `model`, `api`, `core`, `repository.file`, `transport`, `ingest`, `provider.dwd.mosmix`, `provider.dwd.uv`, `solar`, `outlook` | as today | there |
| `sites` | our contracts and the short form of a dataset; used by the companion too | new |
| `places` | finds places in Germany by name, from a list in the bundle | new |
| `tenant` | owner of each site, the ownership check, `Caller`, the exported services, the cap of ten sites | there |
| `runtime.server` | launch and configuration | there, gains token and CA settings |

`core` stays without owners: `SiteRegistry` and the ingest see all sites, `tenant` stands in front of
it, and only `tenant` is reachable from outside. Two owners at one DWD station already cost one
download.

The owner is an attribute of the stored site in the first step, so the two cannot get apart. PostgreSQL with encrypted coordinates
([ADR-0016](0016-accounts-and-api-keys.md)) comes before strangers may register, not before the
first household.

### Companion

| Bundle | Role | State |
| --- | --- | --- |
| `model`, `api`, `core`, `repository.file`, `solar`, `outlook` | as today | there |
| `provider.ecowitt` | the WS90 | there; needs the portal's hardware module |
| `portal.client` | connections, fetching, storing | there |
| `runtime.companion` | launch and configuration | there |
| `companion` | what a user sees: both connections, duplicates; keeps the accesses. Shows the own station to all | there |

- **One named RSA node per connection** (`rsa.consumer~default`, later `~user-…`), each with the
  account of its access. `import.policy=manual`: the client looks the contract up through its own
  node (`(fennec.node=<name>)`), so data of two connections never meets as the same OSGi service.
- **Fetched data is stored per connection** under `<connection>/<siteId>`, with the time of the
  fetch, in the same repository every other site lies in. So `core`, `solar` and `outlook` run on the
  companion unchanged, and the page reads `WeatherOutlook` from it, never from the server.
- **A site that is no longer in `sites()`** disappears from the page at once and from the disk after
  seven days, so that an empty answer by mistake costs nothing. A failed call removes nothing: the
  last state stays, with its age. A refused one (401, 403) says so on the page.
- **Duplicates are the same coordinates (within 100 m) and the same station.** They are merged for
  display only, never in storage. The user's own connection gives the name, the newer dataset the
  values.
- **The own station stands beside the forecast**, marked `Origin.LOCAL_STATION`, never mixed into it.
  It belongs to a local site that exists without any connection; so it stays visible when the server
  is away or was never there. The local site shows the forecast of the fetched site it is linked to.

### Order

| Step | What | Shows |
| --- | --- | --- |
| 0 | trial: two nodes, one contract, two accounts, one registry | each call carries the right owner |
| 1 | server: `tenant`, `SiteWeather`, token check; sites from configuration with an owner | 401 without, expired or wrong-audience token and without the claim; 403 without the role; owner A never sees B; an access is refused (401) at the portal's own services; a dataset of 1.9 MB passes the gateway |
| 2 | companion with the **default connection**, DWD only | last state survives a restart and a missing server |
| 3 | `SiteAdministration` with its page, removing an owner | users maintain their own sites |
| 4 | connections of single users, duplicates | decided point 3 |
| 5 | own station on the Pi | when there is one |

## Consequences

### Positive

- One place to create, lock and log accesses: the portal. No credential code in the weather server.
- The trust boundary is one bundle, `tenant`. What it does not hand out is not reachable.
- The companion is useful alone, with the server gone, and with either connection missing.
- 1.9 MB per dataset instead of 14.3 MB per site, and nothing at all while nothing is new.

### Costs accepted

- **The weather server does not run without the portal's identity provider.** ADR-0016 already took on
  Keycloak; now the accesses depend on it too.
- **A locked access reads on until its token expires.** Tokens have to be short-lived.
- **The server sees the owner, not which access called.** Locking and logging per access is the
  portal's. If both are ever needed in the service, Fennec Services has to pass more claims on.
- **Everybody on a companion sees the sites of the default connection's owner**, their coordinates
  included. The page on which it is set up says so.
- **Several contracts** instead of one interface with two methods. Server and
  companion have to be on the same contract version.
- **Leaving out provenance has to be undone on arrival**, or values lose their origin. That is code
  with a test of its own.
- **Coordinates lie unencrypted in files** until step PostgreSQL.
- **No HTTP API for others.** Who is not on DDSR cannot read; ADR-0008 stays deferred for that.

## Alternatives considered

| Alternative | Why not |
| --- | --- |
| **`WeatherOutlook` for the companion too** | A finished page. An own station cannot be added properly, and what the companion shows would be fixed by the server. |
| **The whole report in one call** | 14.3 MB for one site today and more with every product; heavy on a Pi. |
| **A role per user instead of the claim** | A role says what someone may do, not whose data it is. |
| **API keys in the weather server (ADR-0016)** | A second place to create and lock what the portal already keeps. |
| **Mapping access → owner in the weather server** | Two lists that must agree; the claim comes with the call. |
| **One process per connection** | Unnecessary: two nodes in one framework work, tried on 2026-12-28, without a measurable cost in memory. |
| **Import through RSA** | Two connections would offer the same interface side by side, and nothing says which is whose. |
| **Duplicates by station alone** | Two places may share a station and are still two places. |

## Open points

- **Portal:** the contract for removing an owner and the list of removals still to be done; whether
  Keycloak can put the user's id into `portal_owner` for people signed in (step 0).
- **Certificate as access:** decided as wanted. Possible way: the companion shows it at Keycloak's token
  endpoint only, instead of the secret (RFC 8705), and gets the same short-lived token; registry,
  weather server and claim stay as they are. The portal finds out whether the gateway can pass it on
  and whether Fennec Services can show one there. The first step uses id and secret.
- **Moving the first page** onto the portal's login: the web app exists as a prototype only.
- **The 100 m** for duplicates is a guess.
- **That an access was refused** is in the log only; the page shows no more than the age of the forecast
  (`Outlook.fetchedAt`).

**Step 2 is done** (2026-12-28, on a PC): a restart without the server keeps the last state, see the
[companion's README](../../org.gecko.weather.runtime.companion/README.md).

**Step 3 is done on our side** (2026-12-28, on a PC): `SiteAdministration` and its page,
the tab "Standorte" of `ui/outlook`. The page has run with a login of the trial, not with the portal's.

**Step 4 is done on our side** (2026-12-29, on a PC): a person gives an access of their own; the server
stays the one the administrator has set, or everybody could make the companion call any address. Results
in the README of `runtime.companion`. Duplicates are covered by unit tests only.

**Step 5 will use MQTT** (decided 2026-12-29, Mark Hoffmann): a LILYGO T3 receives the station and
publishes it, with a client certificate and a topic the portal gives out. No radio stick at the Pi.
**The companion's side is done** (2026-12-29, on a PC, with a broker of our own and made-up telegrams): the
station is a local site, seen by everybody, its measurements beside the forecast of the sites at most 1 km
away. Not yet tried with the real station or the portal's broker.

**Settled by steps 0 and 1** (2026-12-28, one machine, a Keycloak and a broker of our own; results in
the [server's README](../../org.gecko.weather.runtime.server/README.md)): the claim as owner, 401
without it, one token per node with two accounts at one registry, owner A never sees B. Of step 1 the
two cases that need the portal are still open: an access at the portal's own services, and a dataset
through the gateway.
