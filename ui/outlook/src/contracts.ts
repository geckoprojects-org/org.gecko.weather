/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * The contract between the weather view and whatever answers it — in xdp-ui this goes into
 * @xdp/contracts as a service id (XDP_WEATHER_OUTLOOK) beside XDP_DATASOURCE_INVENTORY. Plain
 * values: the view knows no EMF and no registry.
 */

/** A site an outlook can be asked for */
export interface SiteInfo {
  id: string
  name: string
  latitude?: number
  longitude?: number
  timeZone: string
  /** What its forecast comes through; undefined where nothing is fetched from another server */
  connection?: ConnectionInfo
}

/**
 * One hour from `time`. Instant quantities are the values at `time`, period quantities those of
 * the hour that starts there. Missing means no source had the value. Hours before `generatedAt`
 * are the look-back: what was forecast for them, with the station's measurements in `measured`.
 */
export interface HourValue {
  time: Date
  /** °C at 2 m */
  temperature?: number
  dewPoint?: number
  /** total cloud cover, % */
  cloudCover?: number
  /** mm in the hour */
  precipitation?: number
  /** % probability of more than 0.1 mm in the hour */
  precipitationProbability?: number
  /** m/s at 10 m */
  windSpeed?: number
  windGust?: number
  /** degrees the wind comes from, 0 = north */
  windDirection?: number
  /** mean W/m² over the hour, on a horizontal surface */
  globalRadiation?: number
  /** the direct part of it — only where a source splits (ICON-D2, 48 h) */
  directRadiation?: number
  /** the diffuse part */
  diffuseRadiation?: number
  sunElevation?: number
  /** degrees clockwise from north */
  sunAzimuth?: number
  /** WMO present-weather code ww */
  weatherCode?: number
  daylight: boolean
}

/** One calendar day in the site's time zone */
export interface DayValue {
  /** ISO local date */
  date: string
  temperatureMin?: number
  temperatureMax?: number
  precipitation?: number
  precipitationProbability?: number
  sunshineHours?: number
  /** global radiation summed over the day, kWh/m² on a horizontal surface */
  insolation?: number
  cloudCoverMean?: number
  windGustMax?: number
  uvIndexMax?: number
  weatherCode?: number
  sunrise?: Date
  sunset?: Date
  /** when the sun is highest — where a daily maximum such as the UV index sits on a time axis */
  solarNoon?: Date
  daylightHours?: number
}

/**
 * What the site's own station measured last — beside the forecast, never merged into it. Absent
 * without a station. Units as in HourValue; rainTotal is the device's running counter in mm.
 */
export interface ObservationValue {
  /** when the newest of these values was measured */
  time: Date
  providerId: string
  productId: string
  stationId?: string
  temperature?: number
  /** relative humidity, % */
  humidity?: number
  windSpeed?: number
  windGust?: number
  windDirection?: number
  /** W/m² on a horizontal surface, now */
  globalRadiation?: number
  uvIndex?: number
  rainTotal?: number
  /** station health: 1 fine, 0 empty */
  batteryLevel?: number
  capacitorVoltage?: number
  signalStrength?: number
}

/** The own station in one ten-minute slot of the look-back: means, the gust its maximum */
export interface MeasuredPoint {
  /** the slot's middle */
  time: Date
  temperature?: number
  humidity?: number
  windSpeed?: number
  windGust?: number
  windDirection?: number
  globalRadiation?: number
}

/** What a further station forecasts for one hour; units and times as in HourValue */
export interface ForecastPoint {
  time: Date
  temperature?: number
  globalRadiation?: number
}

/** A station the DWD issues a forecast for, at the site shown */
export interface ForecastStation {
  providerId: string
  productId: string
  stationId: string
  name?: string
  distanceMeters?: number
  /** undefined while there is no forecast of it */
  issuedAt?: Date
  fetchedAt?: Date
  /** stands beside the one the hours rest on */
  compared: boolean
  /** of a compared one; the values of the other are the hours */
  points: ForecastPoint[]
}

/** Where a group of quantities came from */
export interface SourceInfo {
  quantities: string
  providerId: string
  productId: string
  location: string
  stationId?: string
  distanceMeters?: number
  issuedAt?: Date
}

export interface OutlookSnapshot {
  siteId: string
  siteName: string
  latitude?: number
  longitude?: number
  timeZone: string
  generatedAt?: Date
  /** when the forecast was fetched from the DWD; stands still while nothing newer arrives */
  fetchedAt?: Date
  hours: HourValue[]
  /** today, mainly for its sun events and UV maximum; temperatures only cover the hours still known */
  today?: DayValue
  days: DayValue[]
  sources: SourceInfo[]
  /** the one the hours rest on, then those added to compare */
  stations: ForecastStation[]
  /** the own station's newest values, when one is bound to the site */
  observation?: ObservationValue
  /** the own station over the look-back — the hours before `generatedAt` that `hours` starts with */
  measured: MeasuredPoint[]
}

/**
 * How the weather server was last found that a companion fetches its sites from. FAILED: not reached;
 * REFUSED: the access is not accepted. In both cases the sites are the stored ones.
 */
export type ConnectionState = 'PENDING' | 'CONNECTED' | 'FAILED' | 'REFUSED'

/** How a connection was last found */
export interface ConnectionInfo {
  state: ConnectionState
  /** The person's own, not the one everybody shares */
  own: boolean
  /** When the weather server last answered through it */
  lastContact?: Date
  /** While it is refused: when what was fetched through it is deleted */
  keptUntil?: Date
}

/** What the weather view asks; one implementation reads the registry, one makes up examples. */
/** The site id of the own station where it stands alone */
export const STATION_ALONE = 'station'

/** How the way from the station to here is; what each means stands in STATION_ACTIVITY */
export type StationActivity = 'UNREACHABLE' | 'OFFLINE' | 'ACTIVE' | 'TESTING' | 'SILENT'

/** Where the measurements of the own station are shown */
export interface StationPlace {
  name: string
  siteId: string
  /** By hand; otherwise it follows from the distance */
  chosen: boolean
  /** undefined from a companion that does not say */
  activity?: StationActivity
  /** The newest measurement; undefined while there is none */
  lastSeen?: Date
}

export interface WeatherOutlook {
  /** Where the answers come from, for the line under the view */
  origin(): string
  /** True for made-up data — the view says so */
  readonly examples: boolean
  sites(): Promise<SiteInfo[]>
  /** As the last answer of `sites` said it; undefined where nothing is fetched from another server */
  connection?(): ConnectionState | undefined
  /** As the last answer of `sites` said it; undefined without a weather station of one's own */
  station?(): StationPlace | undefined
  /** Shows the station's measurements at this site from now on; empty: at the one around the station */
  assignStation?(siteId: string): Promise<void>
  outlook(siteId: string): Promise<OutlookSnapshot>
}

// --- Sites ---------------------------------------------------------------------------------------

/** A DWD station near a place */
export interface StationInfo {
  id: string
  name: string
  distanceMeters?: number
}

/** A place found by its name */
export interface PlaceInfo {
  name: string
  /** tells it from others of the name */
  region: string
  latitude: number
  longitude: number
}

/** A site of the person signed in */
export interface OwnSite {
  id: string
  name: string
  latitude: number
  longitude: number
  station?: StationInfo
  /** true when the person chose the station, false when it is simply the nearest */
  stationFixed: boolean
  /** shown beside it */
  added: StationInfo[]
}

/** Why the server refuses something; UNKNOWN_SITE also stands for a site of somebody else */
export type RefusalReason = 'ACCESS' | 'IN_USE' | 'FULL' | 'NAME' | 'POSITION' | 'STATION' | 'STATION_LIMIT' | 'NOT_COVERED' | 'LIMIT' | 'NOT_READY' | 'UNKNOWN_SITE' | 'SIGNED_OUT' | 'NOT_ALLOWED'

export class Refusal extends Error {
  constructor(readonly reason: RefusalReason) {
    super(reason)
  }
}

/** How many sites a person may have — SiteAdministration.MAX_SITES */
export const MAX_SITES = 10

/** How many stations may stand beside a site's own — SiteAdministration.MAX_ADDED_STATIONS */
export const MAX_ADDED_STATIONS = 2

/** The person's own sites on the weather server. Whose they are the server reads from the login. */
export interface SiteAdministration {
  origin(): string
  readonly examples: boolean
  /** False when the registry has no such service: a companion shows sites, it keeps none */
  available(): Promise<boolean>
  sites(): Promise<OwnSite[]>
  /** Places with a name like this, best first */
  findPlaces(name: string, max: number): Promise<PlaceInfo[]>
  propose(latitude: number, longitude: number, max: number): Promise<StationInfo[]>
  /** An empty stationId means the nearest */
  create(name: string, latitude: number, longitude: number, stationId: string): Promise<OwnSite>
  rename(siteId: string, name: string): Promise<OwnSite>
  assignStation(siteId: string, stationId: string): Promise<OwnSite>
  addStation(siteId: string, stationId: string): Promise<OwnSite>
  dropStation(siteId: string, stationId: string): Promise<OwnSite>
  remove(siteId: string): Promise<void>
}

/** The access a person has given a companion; the secret is never read back */
export interface OwnAccess {
  /** undefined when there is none */
  clientId?: string
  connection?: ConnectionState
  /** When the weather server last answered with it */
  lastContact?: Date
  /** While it is refused: when what was fetched through it is deleted */
  keptUntil?: Date
}

/** The person's own connection from a companion to the weather server */
export interface OwnConnection {
  access(): Promise<OwnAccess>
  connect(clientId: string, secret: string): Promise<OwnAccess>
  disconnect(): Promise<void>
}
