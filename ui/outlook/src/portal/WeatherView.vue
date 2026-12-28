<script setup lang="ts">
/**
 * The weather as a view of the portal. At the weather server (`server`) a person sees the forecast of
 * their own sites and maintains them; at a companion only the forecast it has fetched.
 */
import { ref } from 'vue'
import SitesPage from '../view.sites/SitesPage.vue'
import WeatherPage from '../view.weather/WeatherPage.vue'
import { noSites } from '../view.weather/weather.js'
import { Calls, type TokenSource } from './calls.js'
import { PortalOutlook, PortalSites } from './services.js'

const props = defineProps<{ kind: 'server' | 'companion'; token: TokenSource; base?: string }>()

const base = props.base ?? (props.kind === 'server' ? '/api/weather/gecko-weather' : '/api/weather-companion/gecko-weather')
const outlook = new PortalOutlook(new Calls(`${base}/${props.kind === 'server' ? 'ownoutlook' : 'weatheroutlook'}`, props.token))
const sites = props.kind === 'server' ? new PortalSites(new Calls(`${base}/siteadministration`, props.token)) : undefined

const tab = ref<'weather' | 'sites'>('weather')
</script>

<template>
  <div>
    <nav v-if="sites" class="weather-tabs" aria-label="Wetter">
      <button type="button" class="chip" :aria-pressed="tab === 'weather'" @click="tab = 'weather'">Vorhersage</button>
      <button type="button" class="chip" :aria-pressed="tab === 'sites'" @click="tab = 'sites'">Meine Standorte</button>
    </nav>
    <SitesPage v-if="sites && tab === 'sites'" :source="sites" embedded />
    <WeatherPage v-else :outlook="outlook" embedded>
      <template #empty="{ connection }">
        <div role="status">
          <template v-if="sites">
            <p>Sie haben noch keinen Standort angelegt.</p>
            <button type="button" class="btn" @click="tab = 'sites'">Standort anlegen</button>
          </template>
          <p v-else>{{ noSites(connection) }}</p>
        </div>
      </template>
    </WeatherPage>
  </div>
</template>

<style scoped>
.weather-tabs { display: flex; gap: 8px; margin: 0 0 22px; }
</style>
