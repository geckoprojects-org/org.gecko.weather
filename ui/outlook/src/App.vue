<script setup lang="ts">
/**
 * The demo host's frame: the weather view, and the sites view where the registry offers the service,
 * remembered in the URL (`?view=sites`). The weather view falls back to examples by itself. In xdp-ui
 * the shell's navigation does this; each view is an XDP_VIEW of its own. The house's views (PV,
 * inverter) live in the HANS workspace, not here.
 */
import { onMounted, ref } from 'vue'
import type { SiteAdministration, WeatherOutlook } from './contracts.js'
import SitesPage from './view.sites/SitesPage.vue'
import WeatherPage from './view.weather/WeatherPage.vue'

const props = defineProps<{ outlook: WeatherOutlook; outlookFallback: WeatherOutlook; administration: SiteAdministration }>()

type View = 'weather' | 'sites'
const view = ref<View>(new URLSearchParams(window.location.search).get('view') === 'sites' ? 'sites' : 'weather')
/** The tab is there where the registry has the service: at the weather server, not at a companion */
const administers = ref(false)

onMounted(async () => {
  administers.value = await props.administration.available()
  if (!administers.value && view.value === 'sites') show('weather')
})

function show(v: View): void {
  view.value = v
  const url = new URL(window.location.href)
  if (v === 'weather') url.searchParams.delete('view')
  else url.searchParams.set('view', v)
  window.history.replaceState(null, '', url)
}
</script>

<template>
  <nav class="tabs" aria-label="Ansichten">
    <button type="button" :aria-current="view === 'weather' ? 'page' : undefined" @click="show('weather')">Wetter</button>
    <button v-if="administers" type="button" :aria-current="view === 'sites' ? 'page' : undefined" @click="show('sites')">Standorte</button>
  </nav>
  <WeatherPage v-if="view === 'weather'" :outlook="props.outlook" :fallback="props.outlookFallback" />
  <SitesPage v-else-if="administers" :source="props.administration" />
  <p v-else class="waiting">Suche den Wetterserver …</p>
</template>

<style scoped>
.tabs { display: flex; gap: 4px; padding: 18px 40px 0; }
.tabs button {
  font: inherit;
  font-size: 13.5px;
  color: var(--muted);
  background: none;
  border: 1px solid transparent;
  border-radius: 8px;
  padding: 6px 12px;
  cursor: pointer;
}
.tabs button:hover { color: var(--ink); }
.tabs button[aria-current='page'] { color: var(--ink); background: var(--surface); border-color: var(--line-2); }
.waiting { padding: 36px 40px; color: var(--muted); }
@media (max-width: 760px) { .tabs { padding: 14px 16px 0; } }
</style>
