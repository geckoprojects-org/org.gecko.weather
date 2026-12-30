/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
import { describe, expect, it } from 'vitest'
import { loadHidden, measuredHours, saveHidden } from '../src/view.weather/weather.js'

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

describe('what is hidden', () => {
  it('is kept, and nonsense or no storage hides nothing', () => {
    let kept = ''
    const storage = { getItem: () => kept, setItem: (_: string, v: string) => void (kept = v) }
    saveHidden(storage, ['temp', 'rain'])
    expect(loadHidden(storage)).toEqual(['temp', 'rain'])
    kept = 'x,,temp'
    expect(loadHidden(storage)).toEqual(['temp'])
    expect(loadHidden(undefined)).toEqual([])
    expect(loadHidden({ getItem: () => { throw new Error('blocked') } })).toEqual([])
  })
})
