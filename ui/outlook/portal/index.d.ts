import type { DefineComponent } from 'vue'

/** A fresh access token of the person signed in, or null without one */
export type TokenSource = () => Promise<string | null>

export declare const WeatherView: DefineComponent<{
  /** `server`: own sites and their forecast; `companion`: the forecast it has fetched */
  kind: 'server' | 'companion'
  token: TokenSource
  /** Where the services are; `/api/weather/gecko-weather` or `/api/weather-companion/gecko-weather` without it */
  base?: string
}>
