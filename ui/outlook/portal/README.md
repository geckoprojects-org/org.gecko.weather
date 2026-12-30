# @gecko-weather/portal-view

The weather as a view of the portal, built from `ui/outlook` of
[org.gecko.weather](https://github.com/geckoprojects-org/org.gecko.weather). Not published; the
commit is in the file name.

```ts
import '@gecko-weather/portal-view/style.css'
import { WeatherView } from '@gecko-weather/portal-view'

readonly wide = true
readonly component: Component = () => h(WeatherView, { kind: 'server', token: () => this.session?.token() ?? Promise.resolve(null) })
```

| `kind` | Calls | Role |
| --- | --- | --- |
| `server` | `ownoutlook`, `siteadministration` under `/api/weather/gecko-weather` | `weather-user` |
| `companion` | `weatheroutlook`, `ownconnection`, `stationsite` under `/api/weather-companion/gecko-weather` | the gateway's |

`vue` and `@emfts/core` come from the portal, and so do the classes and colours of `ui.tokens`
(`btn`, `chip`, `list`, `tiles`, `dim`, `section-title`, `--ink`, …), light and dark. The page brings
no title and leaves the address bar alone.
