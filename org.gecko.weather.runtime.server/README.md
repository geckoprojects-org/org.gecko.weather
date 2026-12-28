# org.gecko.weather.runtime.server

The weather server: DWD MOSMIX_L in, the remote service `SiteWeather` out, announced to a DDSR broker.
It hands every caller the sites of the owner named in the verified token and no others, and lets people
maintain theirs through `SiteAdministration`
([ADR-0017](../docs/adr/0017-portal-access-and-companion.md)). It runs on **SJRWS** (Jakarta REST 4)
and needs **Java 25** at runtime; the bundles of this workspace stay on Java 21.

| Piece | Does |
| --- | --- |
| `server.bndrun`, `configs/server.json` | the launch, and Configurator defaults that the environment overrides |
| `SiteSetup` | registers a site with its owner from configuration, rebinds it when a provider appears, starts the first run |
| [`org.gecko.weather.sites`](../org.gecko.weather.sites) | the contract and the short form datasets travel in, for both sides |
| [`org.gecko.weather.tenant`](../org.gecko.weather.tenant) | whose site is whose |
| [`org.gecko.weather.portal.client`](../org.gecko.weather.portal.client) | the counterpart: one connection, fetches what is new and stores it; runs in the [companion](../org.gecko.weather.runtime.companion) |

## Environment

| Variable | Default | |
| --- | --- | --- |
| `WEATHER_SITE_ID` | *(empty)* | the site; empty registers none |
| `WEATHER_SITE_OWNER` | *(empty)* | the owner's id as in the token's claim; without one **nobody** sees the site |
| `WEATHER_SITE_LATITUDE`, `WEATHER_SITE_LONGITUDE` | — | required with a site id |
| `WEATHER_SITE_NAME`, `WEATHER_SITE_ELEVATION` | the id, unknown | |
| `WEATHER_DATA` | `data/weather-server` | the repository's folder |
| `WEATHER_HTTP_HOST`, `WEATHER_HTTP_PORT` | `127.0.0.1`, `19093` | what the server binds |
| `WEATHER_CONTEXT_PATH` | `weather` | the path everything lies under, without a leading slash; `WEATHER_PUBLIC_URL` has to end with it |
| `WEATHER_PUBLIC_URL` | `http://localhost:19093/weather` | what it announces; the address the caller dials |
| `DDSR_BROKER_URL` | `http://localhost:18887/ddsr/rest` | the broker |
| `WEATHER_CLIENT_ID`, `WEATHER_TOKEN_URI` | *(empty)* | the account and where it gets tokens |
| `WEATHER_BROKER_SCOPE` | `ddsr-broker` | the scope that brings the broker's audience |
| `WEATHER_ISSUER`, `WEATHER_JWKS_URI` | *(empty)* | whose tokens the server accepts. **Without them the service is not offered**, never offered open |
| `WEATHER_AUDIENCE` | `weather` | what a caller's token must be for |
| `WEATHER_ROLES_CLAIM`, `WEATHER_OWNER_CLAIM` | `realm_access.roles`, `portal_owner` | where roles and owner are read |
| `WEATHER_TRUSTSTORE`, `WEATHER_TRUSTSTORE_PASSWORD` | *(empty)* | an own CA (PKCS12); not tested yet |

The **client secret** is a file named `weather_client_secret` in the folder given as
`-Dorg.apache.felix.configadmin.plugin.interpolation.secretsdir=…`, `/run/secrets` in a container.

## What the identity provider has to have

- The server's account: roles `service-provider` **and `service-consumer`**. Without the second the
  broker drops the server after 60 s, and the server's log says nothing about it.
- An access: roles `service-consumer` and `weather-reader`, and the claim `portal_owner` fixed at the
  client.
- A person: role `weather-user`, and the claim `portal_owner` with their id.
- Client scopes `ddsr-broker` and `weather`, each bringing the audience of its name. The client asks
  for the one it needs.

## Export

```bash
./gradlew jar
./gradlew :org.gecko.weather.runtime.server:export.server --rerun
java -Xmx512m -Dorg.apache.felix.configadmin.plugin.interpolation.secretsdir=/run/secrets \
  -jar org.gecko.weather.runtime.server/generated/distributions/executable/server.jar
```

Both, in this order: export takes the bundles as they lie there and does not build a changed one.
`--rerun` counts only for the task right before it.

bnd does not notice a new snapshot of Fennec Services or SJRWS by itself, nor with
`--refresh-dependencies`. Look at `Bundle-Version` of `org.eclipse.fennec.services.*` in the exported
jar; it has to be `0.1.0.202612281120` or later.

## Why it is configured like this

- **A site from the environment comes back** within seconds when its owner removes it: the
  configuration is the operator's word.
- **404 instead of 401** under the server's own path means the broker has not taken the announcement:
  the service is offered only while it is announced.
- **Jetty and the whiteboard** are configured here (`manage.http` off), not by the provider role.
- **`import.policy` is `manual`**: the server needs nothing from the network. Otherwise it would look
  for its own internals at the broker and import what is announced there under their names.
- **The client's answer limit is 8 MB** (`max.body.bytes`). A MOSMIX_L dataset has 1.9 MB, and the
  default for models is one.

## Tested 2026-12-28, one machine, real DWD data, Keycloak 26.4 and a secured broker

One server with a site of Anna's and one of Bert's; one client process with two connections, one
access each, at the same broker.

| Case | Result |
| --- | --- |
| no token, a broken one, an expired one, wrong audience, no `portal_owner` | 401 |
| no role `weather-reader`, or `weather-user` for `SiteAdministration` | 403 |
| a new site | has its first forecast 1.6 s later |
| rename or remove somebody else's site | the same answer as for an unknown one, nothing changed |
| an eleventh site, no such station, a place without a station near | refused with the reason |
| a removed site | nothing of it left on the disk |
| each connection | its owner's site and no other, each dataset fetched once |
| `portal_owner` as a parameter of the token request | ignored |
| somebody else's site, an unknown one | the same answer (HTTP 500, "Unknown site") |
| server gone, then back | both connections keep the last state, then go on |

Not tested: two machines, HTTPS with an own CA, the portal's gateway, the portal's Keycloak.
