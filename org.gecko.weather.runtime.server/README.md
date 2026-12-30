# org.gecko.weather.runtime.server

The weather server: DWD MOSMIX_L and the UV index in, the remote service `SiteWeather` out, announced to a DDSR broker.
It hands every caller the sites of the owner named in the verified token and no others, and lets people
maintain theirs through `SiteAdministration` and see their forecast through `OwnOutlook`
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
| `WEATHER_BROKER_SCOPE` | *(empty)* | the scope that brings the broker's audience, where the identity provider wants to be asked for it; Keycloak refuses one it does not know |
| `WEATHER_ISSUER`, `WEATHER_JWKS_URI` | *(empty)* | whose tokens the server accepts. **Without them the service is not offered**, never offered open |
| `WEATHER_AUDIENCE` | `weather` | what a caller's token must be for |
| `WEATHER_ROLES_CLAIM`, `WEATHER_OWNER_CLAIM` | `realm_access.roles`, `portal_owner` | where roles and owner are read |
| `WEATHER_TRUSTSTORE`, `WEATHER_TRUSTSTORE_PASSWORD` | *(empty)* | an own CA (PKCS12) for the registry only, not for tokens and keys. Give the CA to the whole JVM instead, see [Container](#container) |

The **client secret** is a file named `weather_client_secret` in the folder given as
`-Dorg.apache.felix.configadmin.plugin.interpolation.secretsdir=…`, `/run/secrets` in a container.

## The UV index

MOSMIX has none; [`provider.dwd.uv`](../org.gecko.weather.provider.dwd.uv) brings the daily maximum for
today and the days the file reaches (three more on 2026-12-30). One file of 7 MB a day serves every
site; a new site has it fetched once more. Sites from before get it at the first run after the start,
a station chosen by hand stays chosen. A place outside the ICON-EU grid has none.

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

## Container

```bash
./gradlew jar && ./gradlew :org.gecko.weather.runtime.server:export.server --rerun
cd org.gecko.weather.runtime.server
podman build --platform linux/amd64 -t localhost/gecko-weather-server:$(git rev-parse --short HEAD) .
```

Always say the platform: the digest of the base image stands for all of them, and without `--platform`
podman takes the one that was built last, an ARM image on a PC included, without a word.

| | |
| --- | --- |
| user | `10001:10001`, no capabilities needed, the root file system may be read-only with a writable `/tmp` |
| port | 19093, on all interfaces |
| data | `/var/lib/weather`, a volume that has to last |
| client secret | the file `/run/secrets/weather_client_secret`, readable for that user |
| own CA | mount it as `/certificates/<name>.crt` and set `USE_SYSTEM_CA_CERTS=1`; the public CAs stay, which the DWD needs |
| memory | heap 512 MB, seen up to 520 MB in the container and 660 MB outside one; give it 1 GB |
| outgoing | `opendata.dwd.de`, `www.dwd.de`, the registry, the identity provider; HTTPS |
| ready | `GET <path>/gecko-weather/siteweather/sites` without a token: 401 ready, 404 not announced (yet). No liveness check: it is 404 as well while the registry is away, and a restart does not help then |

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
| no role `weather-reader`, or `weather-user` for `SiteAdministration` and `OwnOutlook` | 403 |
| a new site | has its first forecast 1.6 s later |
| rename or remove somebody else's site | the same answer as for an unknown one, nothing changed |
| an eleventh site, no such station, a place without a station near | refused with the reason |
| a removed site | nothing of it left on the disk |
| `OwnerData.forget` | 401 without a token, 403 for an access; as the portal: the owner's sites are gone, others stay, a repetition is fine |
| each connection | its owner's site and no other, each dataset fetched once |
| `portal_owner` as a parameter of the token request | ignored |
| somebody else's site, an unknown one | the same answer (HTTP 500, "Unknown site") |
| server gone, then back | both connections keep the last state, then go on |

The container, everything over HTTPS behind a gateway with a CA of its own, path `api/weather`: with
the CA it is announced and answers 4 s after a restart, its sites still there; without the CA it is
not announced (404).

In the portal, by its own session (2026-12-28): 26 checks through its gateway and Keycloak passed, a
dataset of 1.9 MB among them.

Not tested: two machines, hours of operation.
