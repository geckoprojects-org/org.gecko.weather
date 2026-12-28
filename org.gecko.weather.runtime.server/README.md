# org.gecko.weather.runtime.server

The weather server: DWD MOSMIX_L in, the remote service `WeatherOutlook` out, announced to a DDSR
broker. It runs on **SJRWS** (Jakarta REST 4) instead of Jersey and needs **Java 25** at runtime; the
bundles of this workspace stay on Java 21. No Gogo, no MCP server, no maps, no gridded products.

| Piece | Does |
| --- | --- |
| `server.bndrun` | the launch |
| `configs/server.json` | Configurator defaults, every value overridable from the environment |
| `SiteSetup` | registers the site from configuration, rebinds it when a provider appears, starts the first run |

The counterpart is [`org.gecko.weather.outlook.client`](../org.gecko.weather.outlook.client): it imports
the service, asks at an interval and keeps the last outlook while the server is away. In memory only —
after a restart without the server it holds nothing.

## Environment

| Variable | Default | |
| --- | --- | --- |
| `WEATHER_SITE_ID` | *(empty)* | the site; empty registers none |
| `WEATHER_SITE_LATITUDE`, `WEATHER_SITE_LONGITUDE` | — | required with a site id |
| `WEATHER_SITE_NAME`, `WEATHER_SITE_ELEVATION` | the id, unknown | |
| `WEATHER_DATA` | `data/weather-server` | the repository's folder |
| `WEATHER_HTTP_HOST`, `WEATHER_HTTP_PORT` | `127.0.0.1`, `19093` | what the server binds |
| `WEATHER_PUBLIC_URL` | `http://localhost:19093/weather` | what it announces; for callers on another machine the LAN name, never `localhost` |
| `DDSR_BROKER_URL` | `http://localhost:18887/ddsr/rest` | the broker, for server and client |
| `WEATHER_CLIENT_INTERVAL` | `60` | client: seconds between two calls |

**There is no authentication yet.** Both sides are open; keep them on `127.0.0.1` until there is.

## Run it on one machine

```bash
./gradlew :org.gecko.weather.runtime.server:export.server :org.gecko.weather.outlook.client:export.client --rerun-tasks

# a broker of its own; a broker.jar built before 2026-12-28 ignores DDSR_HTTP_HOST, the property works in both
DDSR_HTTP_PORT=18887 DDSR_PUBLIC_URL=http://localhost:18887/ddsr/rest DDSR_AUTH_MODE=none \
  java -Dorg.apache.felix.http.host=127.0.0.1 -Dgosh.args=--nointeractive -jar broker.jar

WEATHER_SITE_ID=dresden WEATHER_SITE_LATITUDE=51.05 WEATHER_SITE_LONGITUDE=13.74 \
  java -Xmx512m -jar org.gecko.weather.runtime.server/generated/distributions/executable/server.jar

WEATHER_SITE_ID=dresden \
  java -Xmx256m -jar org.gecko.weather.outlook.client/generated/distributions/executable/client.jar
```

`--rerun-tasks` because the export task does not notice a changed bundle and keeps the old jar.

## Why Jetty is configured here

`manage.http` of the RSA provider role is off and `server.json` configures Jetty and the whiteboard
itself, because the certificate step needs an HTTPS configuration of its own.

`import.policy` is `manual`: the server offers and needs nothing from the network. With the default it
would look for its own internals (`SiteRegistry`, `WeatherDataSink`, …) at the broker and import
whatever is announced there under these names.

`org.eclipse.fennec.services.security.rest` has to be in the launch although there is no
authentication: since the snapshot of 2026-12-28 an application is not offered without it.

## Fennec Services: 2026-12-28 11:21 UTC or later

Older snapshots lose the client's import after a broker restart, or do not import `WeatherOutlook` at
all, and ignore half of `import.policy`. bnd does not notice a new snapshot by itself, nor with
`--refresh-dependencies`: look at `Bundle-Version` of the `org.eclipse.fennec.services.*` bundles in the
exported jar, it has to be `0.1.0.202612281120` or later.

## Tested 2026-12-28, one machine, real DWD data, client as exported

The broker was a `broker.jar` of 2026-12-27, server and client the snapshots of 2026-12-28 11:21 UTC.

| Case | Result |
| --- | --- |
| Broker gone | calls go on |
| Broker and server gone | calls fail, the client keeps the last outlook |
| Broker restarted, server stays | new import, fresh data |
| Broker and server restarted together | new import, fresh data |
| Only the server restarted | fresh data |
| Broker restarted, the server gone shortly after and started again | new import, fresh data (2 of 2) |

Not tested: two machines, a machine that vanishes without closing its connections, any
authentication.
