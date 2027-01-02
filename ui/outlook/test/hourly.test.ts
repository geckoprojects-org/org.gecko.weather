/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
import { createSSRApp, h } from 'vue'
import { renderToString } from 'vue/server-renderer'
import { expect, it } from 'vitest'
import HourlyForecast from '../src/view.weather/HourlyForecast.vue'

it('keeps the checkboxes out of the strip whose hours show their values under the pointer', async () => {
  const time = new Date('2027-01-02T12:00:00Z')
  const html = await renderToString(createSSRApp({
    render: () => h(HourlyForecast, {
      hours: [{ time, daylight: true, temperature: 3 }],
      days: [],
      timeZone: 'Europe/Berlin',
      lines: [{ key: 'dwd', slot: 'main', label: 'DWD Beispiel', state: 'ok', points: [] }],
    } as never),
  }))
  const strip = html.search(/class="hourly"/)
  expect(strip).toBeGreaterThan(0)
  expect(html.slice(0, strip).match(/type="checkbox"/g)).toHaveLength(4)
  expect(html.slice(strip)).not.toContain('type="checkbox"')
})
