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
| `repository.file`, `core`, `solar`, `outlook` | as everywhere: files, the computed sun, the page's view |

A site the server no longer lists disappears at once and is deleted after seven days. Superseded
forecasts are kept for seven days.

## Environment

The connection to the weather server:

| Variable | Default | |
| --- | --- | --- |
| `WEATHER_DEFAULT_BROKER_URL` | `http://localhost:18887/ddsr/rest` | the registry the **server** is announced at |
| `WEATHER_DEFAULT_CLIENT_ID`, `WEATHER_DEFAULT_TOKEN_URI` | *(empty)* | the access and where it gets tokens |
| `WEATHER_DEFAULT_BROKER_SCOPE` | `ddsr-broker` | the scope that brings the registry's audience |
| `WEATHER_DEFAULT_TRUSTSTORE`, `WEATHER_DEFAULT_TRUSTSTORE_PASSWORD` | *(empty)* | an own CA (PKCS12); not tested yet |
| `WEATHER_DEFAULT_INTERVAL` | `300` | seconds between two rounds |

The companion itself:

| Variable | Default | |
| --- | --- | --- |
| `WEATHER_DATA` | `data/weather-companion` | the repository's folder; has to survive a restart |
| `DDSR_BROKER_URL` | `http://localhost:8887/ddsr/rest` | the registry **next to it** |
| `WEATHER_CLIENT_ID`, `WEATHER_TOKEN_URI`, `WEATHER_BROKER_SCOPE` | *(empty)*, *(empty)*, `ddsr-broker` | its own account there |
| `WEATHER_HTTP_HOST`, `WEATHER_HTTP_PORT`, `WEATHER_CONTEXT_PATH` | `127.0.0.1`, `19094`, `weather` | where it listens |
| `WEATHER_PUBLIC_URL` | `http://localhost:19094/weather` | what it announces; for a page the page's own origin |
| `WEATHER_TRUSTSTORE`, `WEATHER_TRUSTSTORE_PASSWORD` | *(empty)* | |
| `WEATHER_OUTLOOK_HOURS`, `WEATHER_OUTLOOK_DAYS`, `WEATHER_OUTLOOK_PAST_HOURS` | `24`, `7`, `6` | what the page gets |

The secrets are the files `weather_default_client_secret` and `weather_client_secret` in the folder
given as `-Dorg.apache.felix.configadmin.plugin.interpolation.secretsdir=…`.

**`WeatherOutlook` checks no token.** Everybody who reaches the port sees the sites with their
coordinates. Keep it on `127.0.0.1` or behind a gateway that asks for a login.

## Export

```bash
./gradlew jar
./gradlew :org.gecko.weather.runtime.companion:export.companion --rerun
```

Both, in this order: export takes the bundles as they lie there and does not build a changed one.

## Tested 2026-12-28, one machine, real DWD data

Server, Keycloak and a secured registry on one side, the companion with a second registry on the
other.

| Case | Result |
| --- | --- |
| first round | site and dataset fetched and stored (97 KB on disk with the sun) |
| server, its registry and Keycloak gone, companion restarted | page shows the stored state |
| all of them back | connection goes on by itself and fetches nothing twice |

It took about 350 MB of memory with `-Xmx256m`. Not tested: a Pi, HTTPS with an own CA, the portal.

## Not there yet

- The page does not say how old the data is: its "Stand" is the time of reading. The issue of the
  forecast is in its list of sources. Nor does it say that an access was refused; the log does.
- Connections of single users, duplicates, the own station (steps 4 and 5 of the ADR).
