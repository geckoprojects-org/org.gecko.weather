# org.gecko.weather.runtime.companion

The companion: runs on the Pi, fetches the sites of its **default connection** from the
[weather server](../org.gecko.weather.runtime.server), stores them and offers them as `WeatherOutlook`
at the registry next to it, where the page in [`ui/outlook`](../ui/outlook) reads them
([ADR-0017](../docs/adr/0017-portal-access-and-companion.md)). It asks the DWD for nothing itself. It
runs on SJRWS and needs **Java 25**.

What it shows comes from its own disk, never from the server: a server that is away, or a restart
without one, changes nothing but the age of the data.

| Piece | Does |
| --- | --- |
| `companion.bndrun`, `configs/companion.json` | the launch, and defaults that the environment overrides |
| [`org.gecko.weather.portal.client`](../org.gecko.weather.portal.client) | one connection: fetches what is new, stores it under `<connection>/<site id>` |
| [`org.gecko.weather.companion`](../org.gecko.weather.companion) | who sees what, and the connections of single persons |
| `repository.file`, `core`, `solar`, `outlook` | as everywhere: files, the computed sun, the page's view |

A site the server no longer lists disappears at once and is deleted after seven days. Superseded
forecasts are kept for seven days.

## Environment

The connection to the weather server:

| Variable | Default | |
| --- | --- | --- |
| `WEATHER_DEFAULT_BROKER_URL` | `http://localhost:18887/ddsr/rest` | the registry the **server** is announced at |
| `WEATHER_DEFAULT_CLIENT_ID`, `WEATHER_DEFAULT_TOKEN_URI` | *(empty)* | the access and where it gets tokens |
| `WEATHER_DEFAULT_BROKER_SCOPE` | `ddsr-broker` | the scope that brings the registry's audience. Not to be emptied: the token for the registry must not be good for the weather server as well, or the server is not called |
| `WEATHER_DEFAULT_TRUSTSTORE`, `WEATHER_DEFAULT_TRUSTSTORE_PASSWORD` | *(empty)* | an own CA (PKCS12) for the registry only; see [Container](#container) for the better way |
| `WEATHER_DEFAULT_INTERVAL` | `300` | seconds between two rounds |

The companion itself:

| Variable | Default | |
| --- | --- | --- |
| `WEATHER_DATA` | `data/weather-companion` | the repository's folder; has to survive a restart |
| `DDSR_BROKER_URL` | `http://localhost:8887/ddsr/rest` | the registry **next to it** |
| `WEATHER_CLIENT_ID`, `WEATHER_TOKEN_URI`, `WEATHER_BROKER_SCOPE` | *(empty)* | its own account there |
| `WEATHER_HTTP_HOST`, `WEATHER_HTTP_PORT`, `WEATHER_CONTEXT_PATH` | `127.0.0.1`, `19094`, `weather` | where it listens |
| `WEATHER_PUBLIC_URL` | `http://localhost:19094/weather` | what it announces; for a page the page's own origin |
| `WEATHER_TRUSTSTORE`, `WEATHER_TRUSTSTORE_PASSWORD` | *(empty)* | |
| `WEATHER_ISSUER`, `WEATHER_JWKS_URI` | *(empty)* | whose tokens it accepts |
| `WEATHER_AUDIENCE` | `weather-companion` | what a caller's token must be for |
| `WEATHER_OWNER_CLAIM`, `WEATHER_ROLES_CLAIM` | `portal_owner`, `realm_access.roles` | who is calling, and with which roles |
| `WEATHER_OWN_CONNECTIONS` | `20` | how many persons can have a connection of their own |
| `WEATHER_OUTLOOK_INTENTS` | `fennec.bearer` | empty: no login |
| `WEATHER_OUTLOOK_HOURS`, `WEATHER_OUTLOOK_DAYS`, `WEATHER_OUTLOOK_PAST_HOURS` | `24`, `7`, `6` | what the page gets |

The secrets are the files `weather_default_client_secret` and `weather_client_secret` in the folder
given as `-Dorg.apache.felix.configadmin.plugin.interpolation.secretsdir=…`.

**`WeatherOutlook` asks for a login.** A valid token for the companion's audience does; which people
get one is the identity provider's business. It has to say who the person is (`portal_owner`), or it is
refused: everybody sees the sites of the default connection, and those of a connection of their own
nobody but them. Without an issuer the service is not offered. Only `WEATHER_OUTLOOK_INTENTS` set to
nothing opens it to everybody who reaches the port, the shared sites with their coordinates: for a trial
on `127.0.0.1`.

## Connections of single persons

A person gives the access they have created at the weather server (`OwnConnection`: `access`, `connect`,
`disconnect`); the server is the one of the default connection. Each connection is a node of its own,
written as configuration like the default one.

- **Each needs an access of its own.** Two nodes with one client id get in each other's way at the
  registry, so one that is in use here is refused.
- **The secret** lies in `$WEATHER_DATA/connections`, readable for the companion's account only (0600), not
  encrypted, and so in every backup of that folder. It is never handed out or logged.
- **The same place in both connections** (same station, at most 100 m apart) is shown once, under the
  name the person gave it and with the newer forecast.
- `OwnerData.forget`, as at the server, removes connection, secret and forecasts of a deleted person. It
  has the role `owner-data-eraser`.

One takes about 0.7 MB of heap and eight threads, measured with two.

## Export

```bash
./gradlew jar
./gradlew :org.gecko.weather.runtime.companion:export.companion --rerun
```

Both, in this order: export takes the bundles as they lie there and does not build a changed one.

## Container

```bash
./gradlew jar && ./gradlew :org.gecko.weather.runtime.companion:export.companion --rerun
cd org.gecko.weather.runtime.companion
podman build --platform linux/amd64 -t localhost/gecko-weather-companion:$(git rev-parse --short HEAD) .     # linux/arm64 for a Pi
```

As the [server's](../org.gecko.weather.runtime.server#container), with these differences: port 19094,
heap 256 MB (give it 512 MB), the secrets `weather_default_client_secret` and, where the registry next
to it asks for a login, `weather_client_secret`. Outgoing it needs the portal of the weather server
only, not the DWD. A CA under `/certificates` has to be readable for user 10001, or it does not start.

## Tested 2026-12-28, one machine, real DWD data

Server, Keycloak and a secured registry on one side, the companion with a second registry on the
other.

| Case | Result |
| --- | --- |
| first round | site and dataset fetched and stored (97 KB on disk with the sun) |
| server, its registry and Keycloak gone, companion restarted | page shows the stored state |
| all of them back | connection goes on by itself and fetches nothing twice |
| server not reachable from the start, or the access refused | `connection="FAILED"` in the answer of `sites`, and the page says so instead of "no site" |
| no token, a forged one, one for another audience | 401 |
| no issuer configured | not offered (404) |
| a person's own connection (2026-12-29) | their sites 2 s later; in nobody else's list, and unknown when asked for by id |
| wrong secret, an access in use, a placeholder as secret | the connection says so, the shared sites stay; refused; refused |
| restart | connected again, nothing to enter |
| `forget`: no token, a person, the portal, the portal again | 401, 403, 204, 204, and nothing left on the disk |

It took about 350 MB of memory with `-Xmx256m`. Not tested: a Pi, HTTPS with an own CA, the portal.

## Not there yet

- The page says when the forecast was fetched from the DWD, and in red when none newer has come for
  nine hours, and that there is no connection to the server. Whether the server was not reached or
  refused the access is in the log only.
- The own station (step 5 of the ADR).
- More than one weather server.
