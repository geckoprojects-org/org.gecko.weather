<script setup lang="ts">
/**
 * The weather of a site: the next 24 hours by the hour, the days after in summary, and where
 * the values come from. In xdp-ui this becomes view.weather, registered under XDP_VIEW; the
 * outlook arrives as a service (XDP_WEATHER_OUTLOOK) and, without the registry bundle, the page
 * shows examples and says so — as view.persistence does.
 */
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { STATION_ALONE, type ConnectionInfo, type ConnectionState, type OutlookSnapshot, type SiteInfo, type SourceInfo, type StationPlace, type WeatherOutlook } from '../contracts.js'
import DayOverview from './DayOverview.vue'
import HourlyForecast from './HourlyForecast.vue'
import SourceChip from './SourceChip.vue'
import { ago, clock, clockSeconds, compass, connectionProblem, dayAndTime, degrees, fixed1, forecastOverdue, hourLabel, kmh, lastSeenText, measuredHours, noSites, STATION_ACTIVITY, stationLines, whole } from './weather.js'

/** The page reads itself anew this often while it is visible — the station reports every minute */
const REFRESH_MS = 60_000
/** A site just created has its first forecast within seconds; asked for this often, and this many times */
const FIRST_MS = 3_000
const FIRST_TRIES = 20

/** `embedded`: a shell around the page has the title, the frame and the address bar */
const props = defineProps<{ outlook: WeatherOutlook; fallback?: WeatherOutlook; embedded?: boolean }>()

const source = ref<WeatherOutlook>(props.outlook)
const sites = ref<SiteInfo[]>([])
/** The site from the URL (`?site=<id>`) first, else the first the registry lists; the choice is kept in the URL */
const siteId = ref<string>(props.embedded ? '' : (new URLSearchParams(window.location.search).get('site') ?? ''))
const snapshot = ref<OutlookSnapshot | null>(null)
const state = ref<'loading' | 'ready' | 'empty' | 'error'>('loading')
const error = ref<string>('')
const connection = ref<ConnectionState>()
const station = ref<StationPlace>()
const stationProblem = ref('')
const assigning = ref(false)
const readAt = ref(new Date())
/** One this page does not know yet is not shown */
const activity = computed(() => (station.value?.activity ? STATION_ACTIVITY[station.value.activity] : undefined))

const timeZone = computed(() => snapshot.value?.timeZone ?? 'Europe/Berlin')
const generated = computed(() => clockSeconds(snapshot.value?.generatedAt, timeZone.value))

async function loadSites(): Promise<void> {
  try {
    sites.value = await source.value.sites()
  } catch (e) {
    if (!props.fallback || source.value === props.fallback) throw e
    console.warn('weather: Registry nicht erreichbar, zeige Beispieldaten', e)
    error.value = e instanceof Error ? e.message : String(e)
    source.value = props.fallback
    sites.value = await source.value.sites()
  }
  connection.value = source.value.connection?.()
  station.value = source.value.station?.()
  readAt.value = new Date()
  if (!sites.value.some((s) => s.id === siteId.value)) siteId.value = sites.value[0]?.id ?? ''
}

async function load(): Promise<void> {
  state.value = 'loading'
  try {
    // every time: sites come and go, and the connection with them
    await loadSites()
    if (!siteId.value) {
      snapshot.value = null
      state.value = 'empty'
      return
    }
    snapshot.value = await source.value.outlook(siteId.value)
    state.value = 'ready'
  } catch (e) {
    error.value = e instanceof Error ? e.message : String(e)
    state.value = 'error'
  }
}

/** The site chosen by hand, empty without one */
const chosenSite = computed(() => (station.value?.chosen ? station.value.siteId : ''))

const choosable = computed(() => sites.value.filter((s) => s.id !== STATION_ALONE))

/** The page then goes to where the station is: that is what one wants to see */
async function assignStation(choice: HTMLSelectElement): Promise<void> {
  assigning.value = true
  stationProblem.value = ''
  try {
    await source.value.assignStation!(choice.value)
    await loadSites()
    if (station.value) siteId.value = station.value.siteId
  } catch (e) {
    stationProblem.value = e instanceof Error ? e.message : String(e)
    // nothing has changed, so the choice shows what still holds
    choice.value = chosenSite.value
  } finally {
    assigning.value = false
  }
  await load()
}

let timer: number | undefined
let first: number | undefined
let tries = 0
/** Asks again soon where the answer is on its way: the first forecast, or the first round of a companion */
watch(state, (now) => {
  if (now === 'loading') return
  window.clearTimeout(first)
  const waiting = now === 'empty' ? connection.value === 'PENDING' : now === 'ready' && !snapshot.value?.hours.length
  if (!waiting) tries = 0
  else if (tries++ < FIRST_TRIES) first = window.setTimeout(() => void load(), FIRST_MS)
})
onMounted(() => {
  void load()
  timer = window.setInterval(() => {
    if (document.visibilityState === 'visible' && state.value !== 'loading') void load()
  }, REFRESH_MS)
})
onUnmounted(() => {
  window.clearInterval(timer)
  window.clearTimeout(first)
  tries = FIRST_TRIES
})
watch(siteId, (now, before) => {
  if (now && !props.embedded) {
    const url = new URL(window.location.href)
    url.searchParams.set('site', now)
    window.history.replaceState(null, '', url)
  }
  if (before && now !== before) void load()
})

const NUMBER_WORDS = ['', 'ein', 'zwei', 'drei', 'vier', 'fünf', 'sechs', 'sieben', 'acht', 'neun', 'zehn']

/** "Nächste sieben Tage" — MOSMIX reaches ten days, the configuration says how many are shown */
function daysTitle(n: number): string {
  if (n === 1) return 'Morgen'
  return `Nächste ${NUMBER_WORDS[n] ?? n} Tage`
}

function dayLength(h: number | undefined): string {
  if (h === undefined) return '–'
  const m = Math.round(h * 60)
  return `${Math.floor(m / 60)} h ${String(m % 60).padStart(2, '0')} min`
}

function distance(m: number | undefined): string {
  if (m === undefined) return ''
  return m < 1000 ? `${Math.round(m)} m` : `${(m / 1000).toLocaleString('de-DE', { maximumFractionDigits: 1 })} km`
}

/** The forecast's current hour — what the station's measurement stands beside */
const currentHour = computed(() => {
  const hours = snapshot.value?.hours ?? []
  const t = (snapshot.value?.generatedAt ?? new Date()).getTime()
  const hour = hours.find((h) => h.time.getTime() <= t && t < h.time.getTime() + 3_600_000) ?? hours[0]
  // with only a compared station there are hours, but nothing in them
  return hour?.temperature === undefined ? undefined : hour
})

/** Without a forecast there is still the picture of what the own station has measured */
const chartHours = computed(() => {
  const s = snapshot.value
  if (!s) return []
  return s.hours.length ? s.hours : measuredHours(s.measured, s.generatedAt ?? new Date(), s.today)
})
const chartTitle = computed(() => {
  const s = snapshot.value
  if (!s?.hours.length) return 'Eigene Station, letzte Stunden'
  return s.hours[0].time.getTime() + 3_600_000 <= (s.generatedAt ?? new Date()).getTime() ? 'Rückblick und nächste 24 Stunden' : 'Nächste 24 Stunden'
})

/** Every station in the picture; what is wrong with one stands at its source too */
const lines = computed(() => (snapshot.value ? stationLines(snapshot.value, station.value) : []))
const problemOf = (s: SourceInfo) => (s.stationId ? lines.value.find((l) => l.stationId === s.stationId)?.problem : undefined)
const withoutSource = computed(() => lines.value.filter((l) => l.problem && !snapshot.value?.sources.some((s) => s.stationId && s.stationId === l.stationId)))

/** The station is silent when its newest value is older than ten minutes */
const observationStale = computed(() => {
  const o = snapshot.value?.observation
  const at = snapshot.value?.generatedAt ?? new Date()
  return !!o && at.getTime() - o.time.getTime() > 10 * 60_000
})

/** The forecast's providers for the current hour, one chip each */
const forecastProviders = computed(() => {
  const seen = new Map<string, { providerId: string; productId: string }>()
  for (const s of snapshot.value?.sources ?? []) {
    if (s.quantities.startsWith('gemessen')) continue
    if (!seen.has(s.providerId)) seen.set(s.providerId, { providerId: s.providerId, productId: s.productId })
  }
  return [...seen.values()]
})

/** Nothing newer has arrived for longer than the DWD takes between two issues */
const overdue = computed(() => forecastOverdue(snapshot.value?.fetchedAt, snapshot.value?.generatedAt))

const issued = (d: Date | undefined): string => dayAndTime(d, timeZone.value)

/** Of the site shown; a companion that does not say it per site says it for all */
const siteConnection = computed<ConnectionInfo | undefined>(
  () => sites.value.find((s) => s.id === siteId.value)?.connection ?? (connection.value && { state: connection.value, own: false }),
)
const disturbed = computed(() => connectionProblem(siteConnection.value))
</script>

<template>
  <section :class="embedded ? undefined : 'view wide'">
    <h1 v-if="!embedded">Wetter{{ snapshot ? ` · ${snapshot.siteName}` : '' }}</h1>
    <p class="intro">
      Die nächsten 24 Stunden Stunde für Stunde, die nächsten Tage im Überblick — je Größe aus der
      Quelle, die für den Standort am nächsten liegt.
    </p>

    <div class="section-head toolbar">
      <label v-if="sites.length > 1" class="site">Standort
        <select v-model="siteId">
          <option v-for="s in sites" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </label>
      <label v-if="station && source.assignStation" class="site">{{ station.name }} bei
        <select :value="chosenSite" :disabled="assigning" @change="assignStation($event.target as HTMLSelectElement)">
          <option value="">automatisch, bis 1 km entfernt</option>
          <option v-for="s in choosable" :key="s.id" :value="s.id">{{ s.name }}</option>
          <option :value="STATION_ALONE">keinem Standort, einzeln zeigen</option>
        </select>
      </label>
      <span v-if="station && activity" class="station-activity" role="status">
        <i :class="activity.tone" aria-hidden="true" />
        <template v-if="!source.assignStation">{{ station.name }}: </template>{{ activity.text }}
        <small>{{ lastSeenText(station.lastSeen, readAt, timeZone) }}</small>
      </span>
      <span class="stamp">
        <template v-if="snapshot?.fetchedAt">Vorhersage geholt {{ issued(snapshot.fetchedAt) }} · </template><template v-if="snapshot">gelesen {{ generated }}</template>
      </span>
      <button class="btn small" type="button" :disabled="state === 'loading'" @click="load()">Neu lesen</button>
    </div>

    <p v-if="stationProblem" class="problem" role="alert">{{ stationProblem }}</p>
    <p v-if="state === 'error'" class="problem" role="alert">{{ error }}</p>
    <slot v-if="state === 'empty'" name="empty" :connection="connection"><p class="problem" role="status">{{ noSites(connection) }}</p></slot>
    <p v-else-if="disturbed" class="problem" role="status">
      {{ disturbed }}{{ siteConnection?.lastContact ? ` Letzter erfolgreicher Abruf: ${issued(siteConnection.lastContact)}.` : '' }}{{ snapshot?.fetchedAt ? ' Zu sehen ist der zuletzt geholte Stand.' : '' }}{{ siteConnection?.keptUntil ? ` Er wird am ${issued(siteConnection.keptUntil)} gelöscht, wenn der Zugang bis dahin nicht wieder gilt.` : '' }}
      <slot name="disturbed" :connection="siteConnection" />
    </p>
    <p v-if="overdue" class="problem" role="status">
      Diese Vorhersage ist alt: Es kommt seit {{ issued(snapshot?.fetchedAt) }} keine neuere an.
    </p>

    <div :class="{ refreshing: state === 'loading' && snapshot }">
      <template v-if="snapshot">
        <h2 v-if="chartHours.length" class="section-title">{{ chartTitle }}</h2>
        <p v-if="snapshot.today" class="today" aria-label="Heute">
          <span class="label">Heute</span>
          <span>Sonnenaufgang <b>{{ clock(snapshot.today.sunrise, timeZone) }}</b></span>
          <span>Sonnenuntergang <b>{{ clock(snapshot.today.sunset, timeZone) }}</b></span>
          <span>Tageslänge <b>{{ dayLength(snapshot.today.daylightHours) }}</b></span>
          <span v-if="snapshot.today.uvIndexMax !== undefined">UV-Index max. <b>{{ fixed1(snapshot.today.uvIndexMax) }}</b>{{ snapshot.today.solarNoon ? ` um ${clock(snapshot.today.solarNoon, timeZone)}` : '' }}</span>
        </p>
        <div v-if="snapshot.observation" class="now" aria-label="Jetzt">
          <div class="now-head">
            <span class="label">Jetzt</span>
            <span class="dim">{{ observationStale ? 'keine aktuellen Werte der eigenen Station, die letzten kamen' : 'gemessen an der eigenen Station' }}{{ observationStale ? ` ${ago(snapshot.observation.time, snapshot.generatedAt)}` : currentHour ? ', Vorhersage daneben' : '' }}</span>
          </div>
          <table v-if="!observationStale || currentHour" class="now-table">
            <thead>
              <tr>
                <th scope="col"></th>
                <th scope="col">Temperatur</th>
                <th scope="col">Luftfeuchte</th>
                <th scope="col">Wind</th>
                <th scope="col">Böen</th>
                <th scope="col">Strahlung</th>
                <th scope="col">UV</th>
              </tr>
            </thead>
            <tbody>
              <tr v-if="!observationStale" class="measured">
                <th scope="row">
                  <SourceChip :provider-id="snapshot.observation.providerId" :product-id="snapshot.observation.productId" :location="snapshot.observation.stationId ? `Station ${snapshot.observation.stationId}` : undefined" />
                  <span class="dim">{{ ago(snapshot.observation.time, snapshot.generatedAt) }}</span>
                </th>
                <td>{{ degrees(snapshot.observation.temperature) }}C</td>
                <td>{{ whole(snapshot.observation.humidity) }} %</td>
                <td>{{ kmh(snapshot.observation.windSpeed) }} km/h {{ compass(snapshot.observation.windDirection) }}</td>
                <td>{{ kmh(snapshot.observation.windGust) }} km/h</td>
                <td>{{ whole(snapshot.observation.globalRadiation) }} W/m²</td>
                <td>{{ fixed1(snapshot.observation.uvIndex) }}</td>
              </tr>
              <tr v-if="currentHour" class="forecast">
                <th scope="row">
                  <SourceChip v-for="p in forecastProviders" :key="p.providerId" :provider-id="p.providerId" :product-id="p.productId" />
                  <span class="dim">{{ hourLabel(currentHour.time, timeZone) }}</span>
                </th>
                <td>{{ degrees(currentHour.temperature) }}C</td>
                <td class="dim">–</td>
                <td>{{ kmh(currentHour.windSpeed) }} km/h {{ compass(currentHour.windDirection) }}</td>
                <td>{{ kmh(currentHour.windGust) }} km/h</td>
                <td>{{ whole(currentHour.globalRadiation) }} W/m²</td>
                <td class="dim">{{ snapshot.today?.uvIndexMax !== undefined ? `max. ${fixed1(snapshot.today.uvIndexMax)}` : '–' }}</td>
              </tr>
            </tbody>
          </table>
          <p v-if="!observationStale && snapshot.observation.batteryLevel !== undefined && snapshot.observation.batteryLevel < 1" class="problem">
            Die Station meldet eine schwache Batterie.
          </p>
        </div>
        <HourlyForecast
          v-if="chartHours.length"
          :hours="chartHours"
          :today="snapshot.today"
          :days="snapshot.days"
          :sources="snapshot.sources"
          :measured="snapshot.measured"
          :now="snapshot.generatedAt"
          :time-zone="timeZone"
          :lines="lines"
        />
        <p v-if="!snapshot.hours.length && snapshot.observation" class="dim">
          Eine Vorhersage gibt es hier noch nicht.{{ siteId === STATION_ALONE ? ' Sie kommt vom nächsten Standort, der vom Wetterserver geholt wird, bis 20 km entfernt.' : '' }}
        </p>
        <p v-else-if="!snapshot.hours.length" class="dim">Für diesen Standort liegen noch keine Werte vor. Die erste Vorhersage ist unterwegs.</p>

        <h2 v-if="snapshot.days.length" class="section-title">{{ daysTitle(snapshot.days.length) }}</h2>
        <DayOverview v-if="snapshot.days.length" :days="snapshot.days" :sources="snapshot.sources" :time-zone="timeZone" />

        <h2 v-if="snapshot.sources.length || withoutSource.length" class="section-title">Quellen</h2>
        <ul v-if="snapshot.sources.length || withoutSource.length" class="list sources">
          <li v-for="s in snapshot.sources" :key="s.productId + s.location" :class="{ silent: problemOf(s) }">
            <span class="product"><SourceChip :provider-id="s.providerId" :product-id="s.productId" /> {{ s.providerId }}/{{ s.productId }}</span>
            <span>{{ s.quantities }}<template v-if="problemOf(s)"> — {{ problemOf(s) }}</template></span>
            <span class="dim">{{ s.location }}{{ s.distanceMeters !== undefined ? ` · ${distance(s.distanceMeters)}` : '' }}{{ s.issuedAt ? ` · ausgegeben ${issued(s.issuedAt)}` : '' }}</span>
          </li>
          <li v-for="l in withoutSource" :key="l.key" class="silent">
            <span class="product">{{ l.slot === 'own' ? 'eigene Station' : 'dwd/MOSMIX_L' }}</span>
            <span>{{ l.label }} — {{ l.problem }}</span>
            <span class="dim">{{ l.stationId ? `Station ${l.stationId}` : '' }}</span>
          </li>
        </ul>
      </template>
      <p v-else-if="state === 'loading'" class="dim">Lese die Vorhersage …</p>
    </div>

    <p v-if="!embedded" class="note">
      {{ source.origin() }}<template v-if="source.examples"> — Beispieldaten, die Registry hat nicht geantwortet.</template>
    </p>
  </section>
</template>

<style scoped>
/* what does not fit goes to the next line as a whole, the reading time first */
.toolbar { margin-top: 0; flex-wrap: wrap; row-gap: 8px; }
.toolbar .btn { white-space: nowrap; }
.site { display: flex; align-items: center; gap: 8px; color: var(--muted); font-size: 13px; }
.site { max-width: 100%; }
.site select {
  min-width: 0;
  font: inherit;
  color: var(--ink);
  background: var(--surface);
  border: 1px solid var(--line-2);
  border-radius: 8px;
  padding: 4px 8px;
}
.station-activity { display: inline-flex; flex-wrap: wrap; align-items: center; gap: 2px 7px; color: var(--ink-2); font-size: 13px; }
.station-activity small { color: var(--muted); font-size: 12px; }
.station-activity i { width: 9px; height: 9px; border-radius: 50%; border: 2px solid var(--muted); box-sizing: border-box; }
/* filled, half, hollow: the dot is not told by its colour alone */
.station-activity i.good { border-color: var(--ok); background: var(--ok); }
.station-activity i.warn { border-color: var(--warn); background: linear-gradient(90deg, var(--warn) 50%, transparent 50%); }
.stamp { color: var(--muted); font-size: 13px; }
.problem { color: var(--crit); }
.today { display: flex; flex-wrap: wrap; gap: 6px 22px; align-items: baseline; margin: -4px 0 14px; color: var(--muted); font-size: 13px; }
.today b { color: var(--ink); font-weight: 600; font-variant-numeric: tabular-nums; }
.today .label { color: var(--ink); font-weight: 600; }
.refreshing { opacity: .55; transition: opacity .2s; }
.sources { list-style: none; margin: 0; padding: 8px 18px; }
.sources li { padding: 5px 0; font-size: 13px; display: grid; grid-template-columns: 250px 1fr auto; gap: 16px; align-items: baseline; }
.sources .silent { color: var(--muted); }
.now {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: 12px;
  padding: 12px 16px 10px;
  margin: 0 0 14px;
}
.now-head { display: flex; gap: 12px; align-items: baseline; margin-bottom: 6px; }
.now-head .label { color: var(--ink); font-weight: 600; }
.now-table { border-collapse: collapse; width: 100%; font-variant-numeric: tabular-nums; }
.now-table th, .now-table td { padding: 5px 10px 5px 0; text-align: left; white-space: nowrap; }
.now-table thead th { color: var(--muted); font-weight: 500; font-size: 12.5px; border-bottom: 1px solid var(--line); }
.now-table tbody th { font-weight: 500; display: flex; gap: 8px; align-items: center; }
.now-table .measured td { color: var(--ink); font-weight: 600; }
.now-table .forecast td { color: var(--ink-2); }
.product { font-family: var(--mono); font-size: 12.5px; }
.dim { color: var(--muted); }
@media (max-width: 760px) {
  .sources li { grid-template-columns: 1fr; gap: 2px; }
  .now-table { display: block; overflow-x: auto; }
}
</style>
