<script setup lang="ts">
/**
 * The person's own sites on the weather server: add one by its place or coordinates, choose its DWD stations,
 * rename and remove. In xdp-ui a view of its own beside view.weather.
 */
import { computed, onMounted, ref } from 'vue'
import { MAX_SITES, type OwnSite, type PlaceInfo, type SiteAdministration, type StationInfo } from '../contracts.js'
import StationChoice from './StationChoice.vue'
import { distanceText, parsePlace, placeLabel, placeText, problemText, stationName } from './sites.js'

const PROPOSALS = 5
const PLACES = 8

const props = defineProps<{ source: SiteAdministration; embedded?: boolean }>()

const sites = ref<OwnSite[]>([])
const loaded = ref(false)
const busy = ref(false)
const problem = ref('')

/** The form for a new site; places and stations belong to exactly the text they were asked for */
const name = ref('')
const place = ref('')
const matches = ref<{ text: string; places: PlaceInfo[] } | null>(null)
const found = ref<{ text: string; latitude: number; longitude: number; of?: PlaceInfo; stations: StationInfo[] } | null>(null)
const newStation = ref('')
const newAdded = ref<string[]>([])

/** The one row that is being changed, and how */
const open = ref<{ id: string; what: 'rename' | 'station' | 'remove' } | null>(null)
const newName = ref('')
const stations = ref<StationInfo[]>([])
const chosen = ref('')
const added = ref<string[]>([])

const full = computed(() => sites.value.length >= MAX_SITES)
const there = computed(() => (found.value?.text === place.value ? found.value : null))
const suggestions = computed(() => (matches.value?.text === place.value && !there.value ? matches.value.places : null))

/** Runs one call at a time and says what went wrong; true when it went well */
async function run(call: () => Promise<void>): Promise<boolean> {
  if (busy.value) return false
  busy.value = true
  problem.value = ''
  try {
    await call()
    return true
  } catch (e) {
    problem.value = problemText(e)
    return false
  } finally {
    busy.value = false
  }
}

async function read(): Promise<void> {
  sites.value = (await props.source.sites()).sort((a, b) => a.name.localeCompare(b.name, 'de'))
  loaded.value = true
}

onMounted(() => void run(read))

/** By coordinates straight to the stations, by a name first to the places called so */
async function search(): Promise<void> {
  const text = place.value
  const at = parsePlace(text)
  if (at) return stationsAt(at.latitude, at.longitude)
  await run(async () => {
    matches.value = { text, places: await props.source.findPlaces(text, PLACES) }
  })
}

async function stationsAt(latitude: number, longitude: number, of?: PlaceInfo): Promise<void> {
  const text = place.value
  await run(async () => {
    found.value = { text, latitude, longitude, of, stations: await props.source.propose(latitude, longitude, PROPOSALS) }
    newStation.value = ''
    newAdded.value = []
    if (of && !name.value) name.value = of.name
  })
}

async function create(): Promise<void> {
  const at = there.value
  if (!at?.stations.length) return search()
  await run(async () => {
    const site = await props.source.create(name.value, at.latitude, at.longitude, newStation.value)
    const further = newAdded.value
    name.value = ''
    place.value = ''
    found.value = null
    matches.value = null
    // the site is there, whatever becomes of its further stations
    await read()
    if (further.length) {
      for (const id of further) await props.source.addStation(site.id, id)
      await read()
    }
  })
}

/** Takes away first, so that there is room for what comes */
async function changeStations(site: OwnSite): Promise<void> {
  const wanted = added.value.filter((id) => id !== (chosen.value || stations.value[0]?.id))
  for (const s of site.added) if (!wanted.includes(s.id)) await props.source.dropStation(site.id, s.id)
  if (chosen.value !== (site.stationFixed ? (site.station?.id ?? '') : '')) await props.source.assignStation(site.id, chosen.value)
  for (const id of wanted) if (!site.added.some((s) => s.id === id)) await props.source.addStation(site.id, id)
}

async function toggle(site: OwnSite, what: 'rename' | 'station' | 'remove'): Promise<void> {
  problem.value = ''
  if (open.value?.id === site.id && open.value.what === what) {
    open.value = null
    return
  }
  if (what === 'station') {
    const ok = await run(async () => {
      const near = await props.source.propose(site.latitude, site.longitude, PROPOSALS)
      // a station chosen earlier may lie further off than the proposals reach
      const before = [...(site.stationFixed && site.station ? [site.station] : []), ...site.added]
      stations.value = [...near, ...before.filter((b) => !near.some((s) => s.id === b.id))]
    })
    if (!ok) return
  }
  newName.value = site.name
  chosen.value = site.stationFixed ? (site.station?.id ?? '') : ''
  added.value = site.added.map((s) => s.id)
  open.value = { id: site.id, what }
}

async function apply(change: () => Promise<unknown>): Promise<void> {
  await run(async () => {
    await change()
    await read()
    open.value = null
  })
}
</script>

<template>
  <section :class="embedded ? undefined : 'view wide'">
    <h1 v-if="!embedded">Meine Standorte</h1>
    <p class="intro">
      Für diese Orte holt der Wetterserver die Vorhersage. Die Werte kommen von einer Station des
      DWD in der Nähe: von der nächsten oder von einer, die Sie selbst festlegen. Weitere Stationen lassen sich zum
      Vergleich dazunehmen.
    </p>

    <p v-if="problem" class="problem" role="alert">{{ problem }}</p>

    <template v-if="loaded">
      <h2 class="section-title">{{ sites.length }} von {{ MAX_SITES }} Standorten</h2>
      <p v-if="!sites.length" class="dim">Noch kein Standort angelegt.</p>
      <ul v-else class="list sites">
        <li v-for="s in sites" :key="s.id">
          <div class="row">
            <span class="name">{{ s.name }}</span>
            <span class="dim place">{{ placeText(s.latitude, s.longitude) }}</span>
            <span v-if="s.station">{{ stationName(s.station.name) }}
              <span class="dim">{{ distanceText(s.station.distanceMeters) }} · {{ s.stationFixed ? 'selbst festgelegt' : 'die nächste' }}</span>
              <span v-if="s.added.length" class="dim beside">dazu {{ s.added.map((a) => stationName(a.name)).join(', ') }}</span>
            </span>
            <span v-else class="dim">noch keine Station</span>
            <span class="buttons">
              <button type="button" class="btn small" :disabled="busy" :aria-expanded="open?.id === s.id && open.what === 'rename'" @click="toggle(s, 'rename')">Umbenennen</button>
              <button type="button" class="btn small" :disabled="busy" :aria-expanded="open?.id === s.id && open.what === 'station'" @click="toggle(s, 'station')">Station</button>
              <button type="button" class="btn small" :disabled="busy" :aria-expanded="open?.id === s.id && open.what === 'remove'" @click="toggle(s, 'remove')">Löschen</button>
            </span>
          </div>
          <form v-if="open?.id === s.id" class="change" @submit.prevent="
            apply(() => open?.what === 'rename' ? source.rename(s.id, newName) : open?.what === 'station' ? changeStations(s) : source.remove(s.id))">
            <label v-if="open.what === 'rename'">Neuer Name <input v-model.trim="newName" required maxlength="100" /></label>
            <StationChoice v-else-if="open.what === 'station'" v-model="chosen" v-model:added="added" :stations="stations" :group="s.id" />
            <p v-else class="ask">„{{ s.name }}“ mit allen gespeicherten Vorhersagen löschen? Das lässt sich nicht rückgängig machen.</p>
            <div class="actions">
              <button type="submit" class="btn small" :disabled="busy">{{ open.what === 'remove' ? 'Endgültig löschen' : 'Speichern' }}</button>
              <button type="button" class="btn small" :disabled="busy" @click="open = null">Abbrechen</button>
            </div>
          </form>
        </li>
      </ul>

      <h2 class="section-title">Neuer Standort</h2>
      <p v-if="full" class="dim">Mehr als {{ MAX_SITES }} Standorte sind nicht möglich. Löschen Sie zuerst einen anderen.</p>
      <form v-else class="new" @submit.prevent="create()">
        <div class="fields">
          <label>Ort oder Koordinaten
            <input v-model="place" required placeholder="Löbichau oder 50.8938, 12.2637" inputmode="text" autocomplete="off" />
            <small>Koordinaten in Grad, wie aus einer Karte kopiert</small>
          </label>
          <label>Name <input v-model.trim="name" :required="!!there" maxlength="100" placeholder="Zuhause" /></label>
        </div>
        <div v-if="suggestions" class="places">
          <template v-if="suggestions.length">
            <p class="dim">Welcher Ort ist gemeint?</p>
            <ul>
              <li v-for="p in suggestions" :key="placeLabel(p) + p.latitude">
                <button type="button" class="btn small" :disabled="busy" @click="stationsAt(p.latitude, p.longitude, p)">{{ placeLabel(p) }}</button>
              </li>
            </ul>
            <p class="dim hint">Ortsverzeichnis: <a href="https://www.geonames.org/" target="_blank" rel="noopener">GeoNames</a>, CC BY 4.0</p>
          </template>
          <p v-else class="problem">Diesen Ort kennt das Verzeichnis nicht. Es enthält Orte in Deutschland, überall sonst helfen Koordinaten.</p>
        </div>
        <template v-if="there">
          <p v-if="there.of" class="dim">{{ placeLabel(there.of) }}, Ortsmitte bei {{ placeText(there.latitude, there.longitude) }}. Genauer geht es mit Koordinaten aus einer Karte.</p>
          <StationChoice v-if="there.stations.length" v-model="newStation" v-model:added="newAdded" :stations="there.stations" group="new" />
          <p v-else class="problem">In der Nähe dieses Ortes hat der DWD keine Station.</p>
        </template>
        <div class="actions">
          <button v-if="there?.stations.length" type="submit" class="btn small" :disabled="busy">Standort anlegen</button>
          <button v-else type="submit" class="btn small" :disabled="busy || !place.trim()">Suchen</button>
        </div>
        <p class="dim hint">Ein Standort bleibt, wo er ist. Für einen anderen Ort legen Sie einen neuen an.</p>
      </form>
    </template>
    <p v-else-if="busy" class="dim">Lese die Standorte …</p>
    <button v-else type="button" class="btn small" @click="run(read)">Noch einmal versuchen</button>

    <p v-if="!embedded" class="note">{{ source.origin() }}<template v-if="source.examples"> — Änderungen gelten nur für diese Sitzung.</template></p>
  </section>
</template>

<style scoped>
.sites { list-style: none; margin: 0; padding: 0; }
.sites li { padding: 12px 18px; border-top: 1px solid var(--line); font-size: 13.5px; }
.sites li:first-child { border-top: 0; }
.row { display: grid; grid-template-columns: minmax(140px, 1fr) 150px minmax(220px, 1.6fr) auto; gap: 6px 18px; align-items: center; }
.name { overflow-wrap: anywhere; }
.beside { display: block; font-size: 12.5px; }
.place { font-variant-numeric: tabular-nums; }
.buttons { display: flex; gap: 6px; flex-wrap: wrap; }
.change { margin: 12px 0 4px; padding-top: 12px; border-top: 1px dashed var(--line-2); }
.ask { margin: 0; }
.new { background: var(--surface); border: 1px solid var(--line); border-radius: 12px; padding: 16px 18px; max-width: 760px; }
.fields { display: grid; grid-template-columns: 1fr 1fr; gap: 10px 18px; margin-bottom: 12px; }
label { display: flex; flex-direction: column; gap: 4px; font-size: 12.5px; color: var(--muted); }
label small { font-size: 11.5px; }
input { font: inherit; font-size: 13px; color: var(--ink); background: var(--sunken); border: 1px solid var(--line-2); border-radius: 6px; padding: 6px 8px; min-width: 0; max-width: 360px; }
.fields input { max-width: none; }
.actions { display: flex; gap: 8px; margin-top: 12px; }
.places ul { list-style: none; margin: 0; padding: 0; display: flex; flex-wrap: wrap; gap: 6px; }
.places p { margin: 0 0 8px; font-size: 13px; }
.hint, .places .hint { font-size: 12px; margin: 12px 0 0; }
.dim { color: var(--muted); }
.problem { color: var(--crit); font-size: 13.5px; }
@media (max-width: 760px) {
  .row, .fields { grid-template-columns: 1fr; }
}
</style>
