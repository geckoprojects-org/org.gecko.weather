<script setup lang="ts">
/**
 * The person's own sites on the weather server: add one by coordinates, choose its DWD station,
 * rename and remove. In xdp-ui a view of its own beside view.weather.
 */
import { computed, onMounted, ref } from 'vue'
import { MAX_SITES, type OwnSite, type SiteAdministration, type StationInfo } from '../contracts.js'
import StationChoice from './StationChoice.vue'
import { distanceText, parsePlace, placeText, problemText } from './sites.js'

const PROPOSALS = 5

const props = defineProps<{ source: SiteAdministration; embedded?: boolean }>()

const sites = ref<OwnSite[]>([])
const loaded = ref(false)
const busy = ref(false)
const problem = ref('')

/** The form for a new site; the stations belong to exactly the place they were asked for */
const name = ref('')
const place = ref('')
const found = ref<{ place: string; stations: StationInfo[] } | null>(null)
const newStation = ref('')

/** The one row that is being changed, and how */
const open = ref<{ id: string; what: 'rename' | 'station' | 'remove' } | null>(null)
const newName = ref('')
const stations = ref<StationInfo[]>([])
const chosen = ref('')

const full = computed(() => sites.value.length >= MAX_SITES)
const position = computed(() => parsePlace(place.value))
const proposals = computed(() => (found.value && found.value.place === place.value ? found.value.stations : null))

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

async function search(): Promise<void> {
  const at = position.value
  if (!at) {
    problem.value = 'Bitte Breite und Länge angeben, zum Beispiel 51.0504, 13.7373.'
    return
  }
  const asked = place.value
  await run(async () => {
    const stationsThere = await props.source.propose(at.latitude, at.longitude, PROPOSALS)
    found.value = { place: asked, stations: stationsThere }
    newStation.value = ''
  })
}

async function create(): Promise<void> {
  const at = position.value
  if (!at || !proposals.value?.length) return search()
  await run(async () => {
    await props.source.create(name.value, at.latitude, at.longitude, newStation.value)
    name.value = ''
    place.value = ''
    found.value = null
    await read()
  })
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
      const own = site.stationFixed && site.station && !near.some((s) => s.id === site.station?.id) ? [site.station] : []
      stations.value = [...near, ...own]
    })
    if (!ok) return
  }
  newName.value = site.name
  chosen.value = site.stationFixed ? (site.station?.id ?? '') : ''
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
      DWD in der Nähe: von der nächsten oder von einer, die Sie selbst festlegen.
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
            <span v-if="s.station">{{ s.station.name }}
              <span class="dim">{{ distanceText(s.station.distanceMeters) }} · {{ s.stationFixed ? 'selbst festgelegt' : 'die nächste' }}</span>
            </span>
            <span v-else class="dim">noch keine Station</span>
            <span class="buttons">
              <button type="button" class="btn small" :disabled="busy" :aria-expanded="open?.id === s.id && open.what === 'rename'" @click="toggle(s, 'rename')">Umbenennen</button>
              <button type="button" class="btn small" :disabled="busy" :aria-expanded="open?.id === s.id && open.what === 'station'" @click="toggle(s, 'station')">Station</button>
              <button type="button" class="btn small" :disabled="busy" :aria-expanded="open?.id === s.id && open.what === 'remove'" @click="toggle(s, 'remove')">Löschen</button>
            </span>
          </div>
          <form v-if="open?.id === s.id" class="change" @submit.prevent="
            apply(() => open?.what === 'rename' ? source.rename(s.id, newName) : open?.what === 'station' ? source.assignStation(s.id, chosen) : source.remove(s.id))">
            <label v-if="open.what === 'rename'">Neuer Name <input v-model.trim="newName" required maxlength="100" /></label>
            <StationChoice v-else-if="open.what === 'station'" v-model="chosen" :stations="stations" :group="s.id" />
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
          <label>Name <input v-model.trim="name" required maxlength="100" placeholder="Zuhause" /></label>
          <label>Breite, Länge
            <input v-model="place" required placeholder="51.0504, 13.7373" inputmode="text" autocomplete="off" />
            <small>in Grad, wie aus einer Karte kopiert</small>
          </label>
        </div>
        <template v-if="proposals">
          <StationChoice v-if="proposals.length" v-model="newStation" :stations="proposals" group="new" />
          <p v-else class="problem">In der Nähe dieses Ortes hat der DWD keine Station.</p>
        </template>
        <div class="actions">
          <button v-if="proposals?.length" type="submit" class="btn small" :disabled="busy">Standort anlegen</button>
          <button v-else type="button" class="btn small" :disabled="busy || !place.trim()" @click="search()">Stationen suchen</button>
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
.hint { font-size: 12px; margin: 12px 0 0; }
.dim { color: var(--muted); }
.problem { color: var(--crit); font-size: 13.5px; }
@media (max-width: 760px) {
  .row, .fields { grid-template-columns: 1fr; }
}
</style>
