/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
import { describe, expect, it } from 'vitest'
import type { ForecastStation, OutlookSnapshot } from '../src/contracts.js'
import { lastSeenText, loadHidden, measuredHours, saveHidden, stationLines } from '../src/view.weather/weather.js'

const at = (iso: string) => new Date(`2026-12-${iso}:00Z`)

describe('the picture without a forecast', () => {
  it('has the hours of the measurements up to now, and knows the night', () => {
    const today = { date: '2026-12-30', sunrise: at('30T07:10'), sunset: at('30T15:10') }
    const hours = measuredHours([{ time: at('30T05:15') }, { time: at('30T08:55') }], at('30T09:05'), today)
    expect(hours.map((h) => h.time.getUTCHours())).toEqual([5, 6, 7, 8, 9])
    expect(hours.map((h) => h.daylight)).toEqual([false, false, true, true, true])
    expect(hours.every((h) => h.temperature === undefined)).toBe(true)
  })

  it('knows the evening before by the sun of today', () => {
    const today = { date: '2026-12-30', sunrise: at('30T07:10'), sunset: at('30T15:10') }
    expect(measuredHours([{ time: at('29T13:30') }], at('29T16:00'), today).map((h) => h.daylight)).toEqual([true, true, false, false])
  })

  it('is empty without measurements', () => {
    expect(measuredHours([], new Date(), undefined)).toEqual([])
  })
})

describe('the stations in the picture', () => {
  const now = at('30T12:00')
  const dwd = (stationId: string, name: string, more: Partial<ForecastStation> = {}): ForecastStation => ({
    providerId: 'dwd', productId: 'MOSMIX_L', stationId, name, compared: false, issuedAt: at('30T09:00'), fetchedAt: at('30T10:00'), points: [], ...more,
  })
  const snapshot = (more: Partial<OutlookSnapshot>): OutlookSnapshot => ({
    siteId: 'home', siteName: 'Löbichau', latitude: 50.9, longitude: 12.3, timeZone: 'Europe/Berlin', generatedAt: now,
    hours: [], measured: [], days: [], sources: [], stations: [], ...more,
  })

  it('are the DWD stations and the own one, each in its slot', () => {
    const lines = stationLines(snapshot({
      stations: [dwd('10567', 'GERA'), dwd('10471', 'LEIPZIG', { compared: true })],
      observation: { time: at('30T11:59'), providerId: 'ecowitt', productId: 'WS90', stationId: '75459' },
    }), { name: 'WS90', siteId: 'home', chosen: true })
    expect(lines.map((l) => [l.slot, l.label, l.state])).toEqual([
      ['main', 'Löbichau (DWD Gera)', 'ok'], ['compared1', 'DWD Leipzig', 'ok'], ['own', 'WS90', 'ok'],
    ])
    expect(new Set(lines.map((l) => l.key)).size).toBe(3)
  })

  it('say when nothing newer arrives, and when nothing ever did', () => {
    const lines = stationLines(snapshot({
      stations: [dwd('10567', 'GERA', { fetchedAt: at('30T02:00') }), dwd('10471', 'LEIPZIG', { compared: true, issuedAt: undefined, fetchedAt: undefined })],
      observation: { time: at('30T11:40'), providerId: 'ecowitt', productId: 'WS90' },
    }))
    expect(lines.map((l) => l.state)).toEqual(['old', 'none', 'old'])
    expect(lines[0].problem).toContain('30.12., 03:00')
    expect(lines[1].problem).toBe('liefert keine Daten')
    expect(stationLines(snapshot({}), { name: 'WS90', siteId: 'home', chosen: true }).map((l) => l.state)).toEqual(['none'])
  })

  it('leave out an own station that stands elsewhere', () => {
    const lines = stationLines(snapshot({ stations: [dwd('10471', 'LEIPZIG')] }), { name: 'WS90', siteId: 'other', chosen: true })
    expect(lines.map((l) => l.slot)).toEqual(['main'])
  })
})

describe('the own station', () => {
  it('says when it last reported, with the day where that helps', () => {
    const now = at('30T12:00')
    expect(lastSeenText(at('30T11:41'), now, 'Europe/Berlin')).toBe('zuletzt gemeldet 12:41')
    expect(lastSeenText(at('29T11:41'), now, 'Europe/Berlin')).toContain('29.12., 12:41')
    expect(lastSeenText(undefined, now, 'Europe/Berlin')).toBe('noch nie gemeldet')
  })
})

describe('what is hidden', () => {
  it('is kept, and nonsense or no storage hides nothing', () => {
    let kept = ''
    const storage = { getItem: () => kept, setItem: (_: string, v: string) => void (kept = v) }
    saveHidden(storage, ['temp', 'home|10567'])
    expect(loadHidden(storage)).toEqual(['temp', 'home|10567'])
    for (kept of ['x,,temp', '{}', 'null', '[1, null]']) expect(loadHidden(storage), kept).toEqual([])
    expect(loadHidden(undefined)).toEqual([])
    expect(loadHidden({ getItem: () => { throw new Error('blocked') } })).toEqual([])
  })
})
