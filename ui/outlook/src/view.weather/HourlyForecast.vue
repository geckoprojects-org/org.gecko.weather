<script setup lang="ts">
/**
 * The next 24 hours as columns: time, sky, temperature, then the meteogram on the same columns —
 * temperature, radiation, precipitation, night, sun and UV in one picture (see Meteogram) — and below it the
 * rain probability and the wind.
 *
 * Wind arrows point where the air goes (a wind from the west points east).
 *
 * The rows above the charts carry every value as text, so the charts add shape, not information
 * one could only get by hovering. Hover or focus on a column shows all of its values at once.
 *
 * The legend takes single lines out of the picture and back. Without a forecast the columns hold what the
 * own station has measured, and the rows that would only say "unknown" are not there.
 */
import { computed, ref, watch } from 'vue'
import type { DayValue, HourValue, MeasuredPoint, SourceInfo } from '../contracts.js'
import Meteogram from './Meteogram.vue'
import SourceChip from './SourceChip.vue'
import WeatherIcon from './WeatherIcon.vue'
import { compass, degrees, fixed1, hourLabel, isMidnight, kmh, loadHidden, saveHidden, shortDay, skyOf, skyText, whole, type Series } from './weather.js'

const props = defineProps<{
  hours: HourValue[]
  today?: DayValue
  days: DayValue[]
  sources?: SourceInfo[]
  /** the own station over the look-back */
  measured?: MeasuredPoint[]
  /** where the look-back ends */
  now?: Date
  timeZone: string
}>()

const HOUR_MS = 3_600_000

const forecast = computed(() => props.hours.some((h) => h.temperature !== undefined))

const storage = typeof window === 'undefined' ? undefined : (() => {
  try {
    return window.localStorage
  } catch {
    return undefined
  }
})()
const hidden = ref<Series[]>(loadHidden(storage))
watch(hidden, (now) => saveHidden(storage, now))

function toggle(s: Series): void {
  hidden.value = hidden.value.includes(s) ? hidden.value.filter((h) => h !== s) : [...hidden.value, s]
}

/** One switch per line or area that there is something of */
const switches = computed(() => {
  const own = (pick: (m: MeasuredPoint) => number | undefined) => (props.measured ?? []).some((m) => pick(m) !== undefined)
  return [
    ...(forecast.value ? [{ series: 'temp', key: 'line temp', label: 'Temperatur, Vorhersage' }] : []),
    ...(own((m) => m.temperature) ? [{ series: 'stationTemp', key: 'line station', label: 'Temperatur, eigene Station' }] : []),
    ...(forecast.value ? [{ series: 'rad', key: 'box direct', label: 'Strahlung, Vorhersage' }] : []),
    ...(own((m) => m.globalRadiation) ? [{ series: 'stationRad', key: 'line station', label: 'Strahlung, eigene Station' }] : []),
    ...(forecast.value ? [{ series: 'rain', key: 'box rain', label: 'Niederschlag' }] : []),
  ] as { series: Series; key: string; label: string }[]
})

/** Hours before now are the look-back */
function isPast(h: HourValue): boolean {
  return !!props.now && h.time.getTime() + HOUR_MS <= props.now.getTime()
}

/** The station's slots inside an hour, folded to one row of values */
function measuredIn(h: HourValue): { temperature?: number; humidity?: number; windSpeed?: number; windGust?: number; globalRadiation?: number } | undefined {
  const from = h.time.getTime()
  const slots = (props.measured ?? []).filter((m) => m.time.getTime() >= from && m.time.getTime() < from + HOUR_MS)
  if (slots.length === 0) return undefined
  const mean = (pick: (m: MeasuredPoint) => number | undefined) => {
    const v = slots.map(pick).filter((x): x is number => x !== undefined)
    return v.length ? v.reduce((a, b) => a + b, 0) / v.length : undefined
  }
  const gusts = slots.map((m) => m.windGust).filter((x): x is number => x !== undefined)
  return {
    temperature: mean((m) => m.temperature),
    humidity: mean((m) => m.humidity),
    windSpeed: mean((m) => m.windSpeed),
    windGust: gusts.length ? Math.max(...gusts) : undefined,
    globalRadiation: mean((m) => m.globalRadiation),
  }
}

function hourText(h: HourValue): string {
  const at = hourLabel(h.time, props.timeZone)
  const m = measuredIn(h)
  if (!forecast.value) return `${at}: gemessen ${degrees(m?.temperature)}, Wind ${kmh(m?.windSpeed)} km/h`
  return `${at}: ${skyText(skyOf(h.weatherCode, h.cloudCover))}, ${degrees(h.temperature)}, ${fixed1(h.precipitation)} mm, Wind ${kmh(h.windSpeed)} km/h`
}

/** The forecast's sources for the tooltip foot — the measured-now note is not one of them */
const forecastSources = computed(() => (props.sources ?? []).filter((s) => !s.quantities.startsWith('gemessen')))

/** Width of one hour */
const COL = 56

const width = computed(() => props.hours.length * COL)
const active = ref<number | null>(null)
/** Today and the next days — the meteogram places their sun events and UV marks */
const sunDays = computed(() => (props.today ? [props.today, ...props.days] : props.days))

function xCenter(i: number): number {
  return i * COL + COL / 2
}

function pick(event: PointerEvent): void {
  const el = event.currentTarget as HTMLElement
  const x = event.clientX - el.getBoundingClientRect().left
  const i = Math.floor(x / COL)
  active.value = i >= 0 && i < props.hours.length ? i : null
}

const hovered = computed(() => (active.value === null ? null : props.hours[active.value]))

/**
 * One row per value — label left, value right-aligned with tabular digits — so that nothing but
 * the digits moves when the pointer goes from hour to hour. Rows drawn in the meteogram carry the
 * key of their mark; secondary rows are indented under their quantity.
 */
const tooltipRows = computed(() => {
  const h = hovered.value
  if (!h) return []
  const split = h.directRadiation !== undefined && h.diffuseRadiation !== undefined
  const m = measuredIn(h)
  if (!forecast.value) {
    return [
      { label: 'Temperatur', value: `${degrees(m?.temperature)}C`, key: 'line station' },
      { label: 'Luftfeuchte', value: `${whole(m?.humidity)} %` },
      { label: 'Strahlung global', value: `${whole(m?.globalRadiation)} W/m²`, key: 'line station' },
      { label: 'Wind', value: `${kmh(m?.windSpeed)} km/h` },
      { label: 'Böen', value: `${kmh(m?.windGust)} km/h`, sub: true },
    ]
  }
  return [
    { label: 'Temperatur', value: `${degrees(h.temperature)}C`, key: 'line temp' },
    ...(m?.temperature !== undefined ? [{ label: 'gemessen', value: `${degrees(m.temperature)}C`, key: 'line station', sub: true }] : []),
    { label: 'Taupunkt', value: `${degrees(h.dewPoint)}C`, sub: true },
    { label: 'Strahlung global', value: `${whole(h.globalRadiation)} W/m²`, key: split ? '' : 'dash' },
    ...(split
      ? [
          { label: 'direkt', value: `${whole(h.directRadiation)} W/m²`, key: 'box direct', sub: true },
          { label: 'diffus', value: `${whole(h.diffuseRadiation)} W/m²`, key: 'box diffuse', sub: true },
        ]
      : []),
    ...(m?.globalRadiation !== undefined ? [{ label: 'gemessen', value: `${whole(m.globalRadiation)} W/m²`, key: 'line station', sub: true }] : []),
    { label: 'Niederschlag', value: `${fixed1(h.precipitation)} mm`, key: 'box rain' },
    { label: 'Wahrscheinlichkeit', value: `${whole(h.precipitationProbability)} %`, sub: true },
    { label: 'Bewölkung', value: `${whole(h.cloudCover)} %` },
    { label: 'Wind', value: `${kmh(h.windSpeed)} km/h ${compass(h.windDirection)}`.trim() },
    { label: 'Böen', value: `${kmh(h.windGust)} km/h`, sub: true },
    ...(m?.windSpeed !== undefined
      ? [{ label: 'gemessen', value: `${kmh(m.windSpeed)} km/h, Böen ${kmh(m.windGust)} km/h`, key: 'line station', sub: true }]
      : []),
    { label: 'Sonnenhöhe', value: `${whole(h.sunElevation)}°` },
    { label: 'Azimut', value: `${whole(h.sunAzimuth)}°`, sub: true },
  ] as { label: string; value: string; key?: string; sub?: boolean }[]
})
const tooltipLeft = computed(() => {
  if (active.value === null) return 0
  const x = xCenter(active.value)
  return Math.min(Math.max(x - 134, 0), width.value - 268)
})
</script>

<template>
  <div class="hourly-frame">
    <div
      class="hourly"
      :style="{ width: `${width}px`, '--col': `${COL}px`, '--n': hours.length }"
      @pointermove="pick"
      @pointerleave="active = null"
    >
      <div v-if="active !== null" class="band" :style="{ left: `${active * COL}px`, width: `${COL}px` }" aria-hidden="true" />

      <div class="row days" aria-hidden="true">
        <span
          v-for="(h, i) in hours"
          :key="'d' + i"
          class="cell"
          :class="{ start: i === 0 || isMidnight(h.time, timeZone) }"
        >{{ i === 0 || isMidnight(h.time, timeZone) ? shortDay(h.time, timeZone) : '' }}</span>
      </div>

      <div class="row times" role="list" aria-label="Stunden">
        <button
          v-for="(h, i) in hours"
          :key="'t' + i"
          type="button"
          role="listitem"
          class="cell time"
          :class="{ night: !h.daylight, past: isPast(h) }"
          :aria-label="hourText(h)"
          @focus="active = i"
          @blur="active = null"
        >{{ hourLabel(h.time, timeZone).slice(0, 2) }}</button>
      </div>

      <div v-if="forecast" class="row sky" aria-hidden="true">
        <span v-for="(h, i) in hours" :key="'s' + i" class="cell" :class="{ night: !h.daylight }" :title="skyText(skyOf(h.weatherCode, h.cloudCover))">
          <WeatherIcon :sky="skyOf(h.weatherCode, h.cloudCover)" :night="!h.daylight" :size="26" />
        </span>
      </div>

      <div class="row temp" aria-hidden="true">
        <span v-for="(h, i) in hours" :key="'v' + i" class="cell value" :class="{ past: isPast(h) }">{{ degrees(forecast ? h.temperature : measuredIn(h)?.temperature) }}</span>
      </div>

      <figure class="chart">
        <figcaption class="legend">
          <span class="switches" role="group" aria-label="Ein- und ausblenden">
            <button
              v-for="s in switches"
              :key="s.series"
              type="button"
              class="line-toggle"
              :aria-pressed="!hidden.includes(s.series)"
              :title="hidden.includes(s.series) ? 'Einblenden' : 'Ausblenden'"
              @click="toggle(s.series)"
            ><i class="key" :class="s.key" />{{ s.label }}</button>
          </span>
          <span v-if="forecast && !hidden.includes('rad')" class="group">
            <span><i class="key box direct" />direkt</span>
            <span><i class="key box diffuse" />diffus</span>
            <span><i class="key dash" />global, wo nicht aufgeteilt</span>
          </span>
          <span><i class="key night" />Nacht</span>
          <span v-if="sunDays.some((d) => d.uvIndexMax !== undefined)"><i class="key uv" />UV-Index, Tagesmaximum</span>
        </figcaption>
        <Meteogram :hours="hours" :days="sunDays" :measured="measured" :now="forecast ? now : undefined" :time-zone="timeZone" :col="COL" :active="active" :hidden="hidden" />
      </figure>

      <div v-if="forecast" class="row prob" aria-hidden="true">
        <span v-for="(h, i) in hours" :key="'p' + i" class="cell value small" :class="{ dim: (h.precipitationProbability ?? 0) < 30 }">
          {{ h.precipitationProbability === undefined ? '–' : `${whole(h.precipitationProbability)} %` }}
        </span>
      </div>

      <div v-if="forecast" class="row wind" aria-hidden="true">
        <span v-for="(h, i) in hours" :key="'w' + i" class="cell value small">
          <svg
            v-if="h.windDirection !== undefined"
            class="arrow"
            width="12"
            height="12"
            viewBox="0 0 12 12"
            :style="{ transform: `rotate(${h.windDirection}deg)` }"
          ><path d="M6 1v10M2.5 7.5 6 11l3.5-3.5" /></svg>
          {{ kmh(h.windSpeed) }}
        </span>
      </div>

      <div v-if="hovered && active !== null" class="tooltip" :style="{ left: `${tooltipLeft}px` }" role="status">
        <div class="tt-head">{{ shortDay(hovered.time, timeZone) }}, {{ hourLabel(hovered.time, timeZone) }} · {{ forecast ? skyText(skyOf(hovered.weatherCode, hovered.cloudCover)) : 'gemessen' }}</div>
        <dl>
          <template v-for="row in tooltipRows" :key="row.label">
            <dt :class="{ sub: row.sub }"><span class="slot"><i v-if="row.key" class="key" :class="row.key" /></span>{{ row.label }}</dt>
            <dd :class="{ sub: row.sub }">{{ row.value }}</dd>
          </template>
        </dl>
        <div v-if="forecast && forecastSources.length" class="tt-sources">
          <div v-for="s in forecastSources" :key="s.productId + s.location" class="tt-source">
            <SourceChip :provider-id="s.providerId" :product-id="s.productId" :location="s.location" />
            <span>{{ s.productId }} · {{ s.quantities }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hourly-frame {
  container-type: inline-size;
  overflow-x: auto;
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 14px 0 12px;
}
.hourly { position: relative; }
.row { display: grid; grid-template-columns: repeat(var(--n), var(--col)); }
.cell { text-align: center; font-variant-numeric: tabular-nums; }
.days .cell { font-size: 12px; color: var(--muted); text-align: left; padding-left: 8px; white-space: nowrap; height: 18px; overflow: visible; }
.days .cell.start { border-left: 1px solid var(--line-2); }
.time {
  font: inherit;
  font-size: 12.5px;
  color: var(--ink-2);
  background: none;
  border: 0;
  padding: 4px 0;
  cursor: default;
}
.time.night, .sky .night { color: var(--muted); }
.time.past { color: var(--muted); }
.temp .value.past { color: var(--ink-2); font-weight: 500; }
.sky .cell { color: var(--ink-2); display: grid; place-items: center; height: 34px; }
.temp .value { font-size: 15px; font-weight: 600; color: var(--ink); padding: 2px 0 0; }
.value.small { font-size: 12px; color: var(--ink-2); display: flex; justify-content: center; align-items: center; gap: 3px; }
.value.small.dim { color: var(--muted); }
.prob { margin-top: 4px; }
.wind { margin-top: 6px; }
.arrow { stroke: currentColor; stroke-width: 1.4; fill: none; stroke-linecap: round; stroke-linejoin: round; }

.chart { margin: 8px 0 0; }
.legend {
  position: sticky;
  left: 0;
  display: flex;
  flex-wrap: wrap;
  gap: 4px 18px;
  font-size: 12px;
  color: var(--muted);
  padding: 0 8px 4px;
  width: max-content;
  /* the visible part of the strip, or what is beyond it could never be reached */
  max-width: 100cqi;
  box-sizing: border-box;
}
.legend span { display: inline-flex; align-items: center; gap: 6px; }
.legend .switches { display: inline-flex; flex-wrap: wrap; gap: 6px; }
.line-toggle {
  font: inherit;
  color: var(--ink-2);
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background: none;
  border: 1px solid var(--line-2);
  border-radius: 999px;
  padding: 4px 10px;
  cursor: pointer;
}
.line-toggle[aria-pressed='false'] { color: var(--muted); border-style: dashed; text-decoration: line-through; }
.line-toggle[aria-pressed='false'] .key { opacity: .35; }
.legend .group { gap: 12px; margin: 0; font-size: inherit; }
.key { display: inline-block; }
.key.line { width: 14px; height: 2px; border-radius: 1px; }
.key.box { width: 10px; height: 10px; border-radius: 2px; }
.key.temp { background: var(--w-temp); }
.key.station { background: var(--w-station); }
.key.direct { background: var(--s2); }
.key.diffuse { background: color-mix(in srgb, var(--s2) 42%, var(--surface)); }
.key.dash { width: 14px; height: 0; border-top: 2px dashed var(--s2); }
.key.rain { background: var(--s1); }
.key.night { width: 12px; height: 10px; border-radius: 2px; background: color-mix(in srgb, var(--ink) 9%, transparent); }
.key.uv { width: 8px; height: 8px; border-radius: 50%; border: 1.4px solid var(--ink-2); }

.band {
  position: absolute;
  top: 0;
  bottom: 0;
  background: color-mix(in srgb, var(--accent) 9%, transparent);
  border-radius: 6px;
  pointer-events: none;
}

.tt-sources { margin-top: 8px; padding-top: 6px; border-top: 1px solid var(--line); display: grid; gap: 4px; }
.tt-source { display: flex; gap: 8px; align-items: center; color: var(--muted); font-size: 11.5px; }
.tt-source span { white-space: normal; }
.tooltip {
  position: absolute;
  top: 56px;
  width: 268px;
  background: var(--sunken);
  border: 1px solid var(--line-2);
  border-radius: 8px;
  padding: 10px 12px;
  font-size: 12.5px;
  pointer-events: none;
  box-shadow: 0 6px 20px rgb(0 0 0 / .25);
  z-index: 2;
}
.tt-head { color: var(--muted); margin-bottom: 6px; }
dl { display: grid; grid-template-columns: 1fr auto; gap: 2px 12px; margin: 0; }
dt { color: var(--muted); display: flex; align-items: center; gap: 6px; white-space: nowrap; }
/* every row has the same key slot, empty or not, so the labels line up */
dt .slot { flex: none; width: 14px; display: inline-flex; align-items: center; justify-content: center; }
dt .slot .key { width: 12px; }
dd { margin: 0; text-align: right; font-weight: 600; color: var(--ink); font-variant-numeric: tabular-nums; white-space: nowrap; }
dt.sub { padding-left: 18px; font-size: 11.5px; }
dd.sub { font-weight: 400; color: var(--ink-2); font-size: 11.5px; }
dt .key.line { height: 2px; border-radius: 1px; }
dt .key.box { width: 9px; height: 9px; border-radius: 2px; }
dt .key.dash { height: 0; border-top: 2px dashed var(--s2); }
</style>
