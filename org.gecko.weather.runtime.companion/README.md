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
| [`org.gecko.weather.provider.ecowitt`](../org.gecko.weather.provider.ecowitt) | the measurements of an own WS90, over MQTT |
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
| `WEATHER_DEFAULT_INTERVAL` | `300` | seconds between two rounds. Every round checks the access and lists the sites |
| `WEATHER_DEFAULT_ANNOUNCEMENTS` | `true` | the server announces new forecasts and they are fetched within seconds. With `false`, or a server that cannot, they are asked for around the time the next is expected, and once an hour |
| `WEATHER_DEFAULT_GRACE_MINUTES` | `30` | if nothing was announced so long after a forecast was expected, it is asked for; at first after five minutes again, then ever more rarely up to once an hour |

The last three hold for the connections of single persons too.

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

An own weather station; without `WEATHER_STATION_MQTT_URL` there is none. Its measurements stand at the
nearest site within 1 km; each person can choose another for themselves (`StationSite`), which is kept in
`connections/station-sites` under `WEATHER_DATA`:

| Variable | Default | |
| --- | --- | --- |
| `WEATHER_STATION_MQTT_URL` | *(empty)* | the broker, `ssl://host:8883` |
| `WEATHER_STATION_MQTT_KEYSTORE` | *(empty)* | PKCS12 file with the companion's certificate and key |
| `WEATHER_STATION_MQTT_TRUSTSTORE` | *(empty)* | PKCS12 file with the broker's CA; empty: the platform's |
| `WEATHER_STATION_MQTT_TOPIC` | `weather-companion/stations/+` | the station's topic without `/state` and `/status`; `+`: the first one heard |
| `WEATHER_STATION_LATITUDE`, `WEATHER_STATION_LONGITUDE` | *(empty)* | where it stands, in decimal degrees; without them it is not shown |
| `WEATHER_STATION_NAME` | `Eigene Wetterstation` | what the place is called |
| `WEATHER_STATION_TIME_ZONE` | `Europe/Berlin` | |
| `WEATHER_STATION_SENSOR` | *(empty)* | the sensor's id as the receiver writes it, `00342b`; empty: the first one heard |
| `WEATHER_STATION_INTERVAL` | `PT2M` | how often a measurement is kept |

The password of both files is the secret `weather_station_mqtt_password`. The other secrets are the files
`weather_default_client_secret` and `weather_client_secret` in the folder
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

## An own station

A receiver (an ESP32 with a radio module) hears the WS90 and publishes to `<topic>/state`, JSON about every
nine seconds, and `<topic>/status`, `online` or `offline`. The companion subscribes to both.

- **Everybody who may see the companion sees the station.** Its measurements stand beside the forecast of
  the sites at most 1 km away, and are never mixed into it. Without such a site the station is a place of its
  own, with the forecast of the nearest site up to 20 km away, or with none.
- **The broker is checked** by its CA and by its name: the certificate has to be valid for the host in the
  URL. The certificates are read again for each connection.
- **What the broker had retained is not kept**, it may be of any age. After a start the next telegram counts.
- **A telegram with `"test": true`** is written to the log and not kept, nor is its sensor taken for the
  station.
- **Measurements stay with their place.** Without coordinates or broker, or more than 100 m away, the
  stored ones are deleted at the start.
- **One station.** Topic and sensor heard first are the ones listened to until the next start. Where a
  neighbour's WS90 can be heard, set `WEATHER_STATION_SENSOR`.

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
| server not reachable | `connection="FAILED"` in the answer of `sites`, for all and for each site, with `lastContact`; the page says so above the stored forecast or instead of "no site" |
| access ended at the server, or another secret | the same with `REFUSED`. Looking at the page checks the access at the token endpoint, at most every 30 s and after a refusal every 2 min; without a look the next round notices it. An access that is accepted again is used at once. Seven days after the first refusal (`keptUntil`) the sites and forecasts of this connection are deleted, by a round that is refused once more; a server that is only away deletes nothing |
| no token, a forged one, one for another audience | 401 |
| no issuer configured | not offered (404) |
| a person's own connection (2026-12-29) | their sites 2 s later; in nobody else's list, and unknown when asked for by id |
| wrong secret, an access in use, a placeholder as secret | the connection says so, the shared sites stay; refused; refused |
| restart | connected again, nothing to enter |
| `forget`: no token, a person, the portal, the portal again | 401, 403, 204, 204, and nothing left on the disk |

It took about 350 MB of memory with `-Xmx256m`. Not tested: a Pi, HTTPS with an own CA, the portal.

### Own station, 2026-12-29

One machine, Mosquitto 2.0.21 with client certificates and an ACL, telegrams made up in the format of the
receiver, no real station.

| Case | Result |
| --- | --- |
| broker not there at the start, or away for a while | connected within the next five seconds after it is back |
| certificate for another name, or of an unknown CA | refused, the reason in the log |
| a device writes to a topic that is not its own | stopped by the broker's ACL, nothing arrives |
| retained telegram after a start | not kept |
| restart | the last measurement is still there |
| no weather server at all | the station alone, no hours or days made up |
| stored forecast of a site at the same place | measurement and forecast one below the other |

## Not there yet

- The page says when the forecast was fetched from the DWD, and in red when none newer has come for
  nine hours, and that there is no connection to the server. Whether the server was not reached or
  refused the access is in the log only.
- The own station with the real device and at the portal's broker.
- More than one weather server.
