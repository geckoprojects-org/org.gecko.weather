/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
import type { ConnectionInfo, ConnectionState, DayValue, ForecastPoint, HourValue, MeasuredPoint, OutlookSnapshot, StationActivity, StationPlace } from '../contracts.js'
import { stationName } from '../view.sites/sites.js'

/**
 * What the view derives from the values: an icon per hour or day, and the formatting. No Vue in
 * here, so that it is testable on its own.
 */

/** The icons the view draws */
export type Sky = 'clear' | 'partly' | 'cloudy' | 'fog' | 'drizzle' | 'rain' | 'sleet' | 'snow' | 'thunder'

/**
 * The icon for a WMO present-weather code (ww) and the cloud cover. Codes 0–3 only describe how
 * the sky changed, so there the cloud cover decides; everything from fog on is the weather itself.
 */
export function skyOf(ww: number | undefined, cloudCover: number | undefined): Sky {
  if (ww !== undefined) {
    if (ww >= 95) return 'thunder'
    if ((ww >= 70 && ww <= 79) || ww === 85 || ww === 86) return 'snow'
    if (ww === 68 || ww === 69 || ww === 83 || ww === 84 || ww === 66 || ww === 67) return 'sleet'
    if ((ww >= 60 && ww <= 65) || (ww >= 80 && ww <= 82) || (ww >= 87 && ww <= 94)) return 'rain'
    if (ww >= 50 && ww <= 59) return 'drizzle'
    if (ww === 45 || ww === 49) return 'fog'
  }
  if (cloudCover === undefined) return 'partly'
  if (cloudCover < 20) return 'clear'
  if (cloudCover < 70) return 'partly'
  return 'cloudy'
}

const SKY_TEXT: Record<Sky, string> = {
  clear: 'klar',
  partly: 'teils bewölkt',
  cloudy: 'bedeckt',
  fog: 'Nebel',
  drizzle: 'Sprühregen',
  rain: 'Regen',
  sleet: 'Schneeregen',
  snow: 'Schnee',
  thunder: 'Gewitter',
}

export function skyText(sky: Sky): string {
  return SKY_TEXT[sky]
}

const COMPASS = ['N', 'NO', 'O', 'SO', 'S', 'SW', 'W', 'NW']

/** The direction the wind comes from as a compass point */
export function compass(degrees: number | undefined): string {
  if (degrees === undefined) return ''
  return COMPASS[Math.round((((degrees % 360) + 360) % 360) / 45) % 8]
}

const nf = (digits: number) => new Intl.NumberFormat('de-DE', { signDisplay: 'negative', minimumFractionDigits: digits, maximumFractionDigits: digits })
const NF0 = nf(0)
const NF1 = nf(1)

/** `12°`, or a dash for a missing value */
export function degrees(v: number | undefined): string {
  return v === undefined ? '–' : `${NF0.format(v)}°`
}

export function fixed1(v: number | undefined): string {
  return v === undefined ? '–' : NF1.format(v)
}

export function whole(v: number | undefined): string {
  return v === undefined ? '–' : NF0.format(v)
}

/** m/s → km/h, whole */
export function kmh(ms: number | undefined): string {
  return ms === undefined ? '–' : NF0.format(ms * 3.6)
}

export function hourLabel(d: Date, timeZone: string): string {
  return new Intl.DateTimeFormat('de-DE', { hour: '2-digit', minute: '2-digit', timeZone }).format(d)
}

export function clock(d: Date | undefined, timeZone: string): string {
  return d ? hourLabel(d, timeZone) : '–'
}

/** "Montag, 5. Oktober" for an ISO local date */
export function dayLabel(isoDate: string): { weekday: string; date: string } {
  const d = new Date(`${isoDate}T12:00:00Z`)
  return {
    weekday: new Intl.DateTimeFormat('de-DE', { weekday: 'long', timeZone: 'UTC' }).format(d),
    date: new Intl.DateTimeFormat('de-DE', { day: 'numeric', month: 'long', timeZone: 'UTC' }).format(d),
  }
}

/** Start of a new local day between two hours — for the date label above the strip */
export function isMidnight(d: Date, timeZone: string): boolean {
  return hourLabel(d, timeZone) === '00:00'
}

export function shortDay(d: Date, timeZone: string): string {
  return new Intl.DateTimeFormat('de-DE', { weekday: 'short', day: 'numeric', month: 'numeric', timeZone }).format(d)
}

/** Nice rounded bounds for a value range, at least `minSpan` wide */
export function niceRange(values: number[], step: number, minSpan: number): [number, number] {
  if (values.length === 0) return [0, minSpan]
  let lo = Math.floor(Math.min(...values) / step) * step
  let hi = Math.ceil(Math.max(...values) / step) * step
  if (hi - lo < minSpan) {
    const mid = (hi + lo) / 2
    lo = Math.floor((mid - minSpan / 2) / step) * step
    hi = lo + Math.ceil(minSpan / step) * step
  }
  return [lo, hi]
}

/** The kind of source a provider is — what the chip says and how it is coloured */
export type SourceKind = 'station' | 'dwd' | 'computed' | 'example' | 'other'

export function sourceKind(providerId: string): SourceKind {
  switch (providerId) {
    case 'ecowitt':
    case 'bresser':
      return 'station'
    case 'dwd':
      return 'dwd'
    case 'gecko':
      return 'computed'
    case 'beispiel':
      return 'example'
    default:
      return 'other'
  }
}

/** "Station", "DWD", "berechnet" — the short word for the chip */
export function sourceLabel(providerId: string): string {
  switch (sourceKind(providerId)) {
    case 'station':
      return 'Station'
    case 'dwd':
      return 'DWD'
    case 'computed':
      return 'berechnet'
    case 'example':
      return 'Beispiel'
    default:
      return providerId
  }
}

/** "vor 2 min", "gerade eben", "vor 3 h" — how old a measurement is */
export function ago(d: Date | undefined, now: Date = new Date()): string {
  if (!d || Number.isNaN(d.getTime())) return '–'
  const s = Math.max(0, Math.round((now.getTime() - d.getTime()) / 1000))
  if (s < 45) return 'gerade eben'
  const m = Math.round(s / 60)
  if (m < 60) return `vor ${m} min`
  const h = Math.round(m / 60)
  if (h < 48) return `vor ${h} h`
  return `vor ${Math.round(h / 24)} Tagen`
}

/** The DWD issues MOSMIX_L every six hours; nine without a newer one means something is held up */
export function forecastOverdue(fetchedAt: Date | undefined, now: Date = new Date()): boolean {
  return !!fetchedAt && now.getTime() - fetchedAt.getTime() > 9 * 3_600_000
}

/** "16:45:12" — for the stamp that moves every minute */
export function clockSeconds(d: Date | undefined, timeZone: string): string {
  if (!d || Number.isNaN(d.getTime())) return '–'
  return new Intl.DateTimeFormat('de-DE', { hour: '2-digit', minute: '2-digit', second: '2-digit', timeZone }).format(d)
}

/** What is wrong with a connection, and what helps; undefined when nothing is */
export function connectionProblem(connection: ConnectionInfo | undefined): string | undefined {
  switch (connection?.state) {
    case 'FAILED':
      return 'Der Wetterserver ist zurzeit nicht erreichbar.'
    case 'REFUSED':
      return connection.own
        ? 'Der Wetterserver lehnt Ihren Zugang ab. Er wurde vermutlich beendet, oder sein Geheimnis wurde erneuert.'
        : 'Der Wetterserver lehnt den gemeinsamen Zugang dieses Portals ab. Er wurde vermutlich beendet, oder sein Geheimnis wurde erneuert. Bitte wenden Sie sich an den Betreiber.'
    default:
      return undefined
  }
}

/** "2.1., 14:09" */
export function dayAndTime(d: Date | undefined, timeZone?: string): string {
  if (!d || Number.isNaN(d.getTime())) return ''
  return new Intl.DateTimeFormat('de-DE', { day: 'numeric', month: 'numeric', hour: '2-digit', minute: '2-digit', timeZone }).format(d)
}

/** Why there is no site to show */
export function noSites(connection: ConnectionState | undefined): string {
  switch (connection) {
    case 'FAILED':
      return 'Der Wetterserver ist nicht erreichbar. Sobald es klappt, erscheinen die Standorte von selbst.'
    case 'REFUSED':
      return 'Der Wetterserver lehnt den Zugang ab. Er wurde vermutlich beendet, oder sein Geheimnis wurde erneuert.'
    case 'PENDING':
      return 'Die Standorte werden gerade vom Wetterserver geholt.'
    case 'CONNECTED':
      return 'Am Wetterserver ist noch kein Standort angelegt.'
    default:
      return 'Kein Standort registriert.'
  }
}

/** The bands of the meteogram; each can be taken out of the picture */
export type Quantity = 'temp' | 'rad' | 'rain'

/** One station in the picture. Every line of it has the colour of its slot, whatever else is shown */
export interface StationLine {
  /** What it is hidden by; the same station at another site is another line */
  key: string
  slot: 'main' | 'compared1' | 'compared2' | 'own'
  label: string
  /** old: nothing newer arrives, and what is there is drawn pale; none: there is nothing */
  state: 'ok' | 'old' | 'none'
  /** What is wrong, for the legend and the sources */
  problem?: string
  stationId?: string
  points: ForecastPoint[]
}

/** What is said about the own station, and the tone of its dot; the words alone must do. */
export const STATION_ACTIVITY: Record<StationActivity, { text: string; tone: 'good' | 'warn' | 'gone' }> = {
  UNREACHABLE: { text: 'keine Verbindung zum Broker', tone: 'gone' },
  OFFLINE: { text: 'Empfänger abgemeldet', tone: 'gone' },
  ACTIVE: { text: 'aktiv', tone: 'good' },
  TESTING: { text: 'Empfänger sendet Testwerte', tone: 'warn' },
  SILENT: { text: 'Empfänger verbunden, keine Werte der Station', tone: 'warn' },
}

/** "zuletzt gemeldet 17:41", with the day where it is not today */
export function lastSeenText(at: Date | undefined, now: Date, timeZone: string): string {
  if (!at) return 'noch nie gemeldet'
  const day = (d: Date) => d.toLocaleDateString('de-DE', { timeZone })
  return `zuletzt gemeldet ${day(at) === day(now) ? clock(at, timeZone) : dayAndTime(at, timeZone)}`
}

/** The own station reports every minute; silent for this long, something is wrong */
const SILENT_MS = 10 * 60_000

/** The stations of a site: the DWD's that the forecast rests on, those added, and the own one where it stands here */
export function stationLines(s: OutlookSnapshot, own?: StationPlace): StationLine[] {
  const now = s.generatedAt ?? new Date()
  const lines: StationLine[] = s.stations.slice(0, 3).map((f, i) => {
    const name = `DWD ${f.name ? stationName(f.name) : f.stationId}`
    const state = !f.issuedAt ? 'none' : forecastOverdue(f.fetchedAt, now) ? 'old' : 'ok'
    return {
      key: `${s.siteId}|${f.stationId}`,
      slot: (['main', 'compared1', 'compared2'] as const)[i],
      label: f.compared ? name : `${s.siteName} (${name})`,
      state,
      problem: state === 'none' ? 'liefert keine Daten' : state === 'old' ? `seit ${dayAndTime(f.fetchedAt, s.timeZone)} keine neueren Daten` : undefined,
      stationId: f.stationId,
      points: f.points,
    }
  })
  if (!lines.length && s.hours.length) lines.push({ key: `${s.siteId}|`, slot: 'main', label: 'Vorhersage', state: 'ok', points: [] })
  const last = s.observation?.time
  if (last || s.measured.length || own?.siteId === s.siteId) {
    const state = !last ? 'none' : now.getTime() - last.getTime() > SILENT_MS ? 'old' : 'ok'
    lines.push({
      key: `${s.siteId}|own`,
      slot: 'own',
      label: own?.name ?? 'Eigene Wetterstation',
      state,
      problem: state === 'none' ? 'liefert keine Daten' : state === 'old' ? `seit ${dayAndTime(last, s.timeZone)} keine Daten` : undefined,
      stationId: s.observation?.stationId,
      points: [],
    })
  }
  return lines
}

/** What is taken out of the picture: quantities by their name, stations by their key */
const HIDDEN_KEY = 'gecko-weather.hidden.2'

/** What was hidden last on this device; without a storage, or with nonsense in it, nothing */
export function loadHidden(storage: Pick<Storage, 'getItem'> | undefined): string[] {
  try {
    const kept: unknown = JSON.parse(storage?.getItem(HIDDEN_KEY) ?? '[]')
    return Array.isArray(kept) ? kept.filter((k): k is string => typeof k === 'string') : []
  } catch {
    return []
  }
}

export function saveHidden(storage: Pick<Storage, 'setItem'> | undefined, hidden: string[]): void {
  try {
    storage?.setItem(HIDDEN_KEY, JSON.stringify(hidden))
  } catch {
    // a private window keeps nothing; the choice then lasts as long as the page
  }
}

const HOUR_MS = 3_600_000
const DAY_MS = 24 * HOUR_MS

/**
 * The columns for measurements without a forecast: the hours they fall into, up to the current one, with
 * nothing in them but whether it is day.
 */
export function measuredHours(measured: MeasuredPoint[], now: Date, today: DayValue | undefined): HourValue[] {
  if (measured.length === 0) return []
  const from = Math.floor(Math.min(...measured.map((m) => m.time.getTime())) / HOUR_MS) * HOUR_MS
  const out: HourValue[] = []
  for (let t = from; t <= now.getTime(); t += HOUR_MS) out.push({ time: new Date(t), daylight: isDay(t + HOUR_MS / 2, today) })
  return out
}

/** By today's sun; that of yesterday evening is the same to a few minutes */
function isDay(t: number, today: DayValue | undefined): boolean {
  const { sunrise, sunset } = today ?? {}
  if (!sunrise || !sunset) return true
  const since = (((t - sunrise.getTime()) % DAY_MS) + DAY_MS) % DAY_MS
  return since < sunset.getTime() - sunrise.getTime()
}
