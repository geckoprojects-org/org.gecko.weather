<script setup lang="ts">
/**
 * The weather as a view of the portal. At the weather server (`server`) a person sees the forecast of
 * their own sites and maintains them; at a companion the forecast it has fetched, for everybody and
 * through the person's own connection.
 */
import { ref } from 'vue'
import SitesPage from '../view.sites/SitesPage.vue'
import WeatherPage from '../view.weather/WeatherPage.vue'
import { noSites } from '../view.weather/weather.js'
import { Calls, type TokenSource } from './calls.js'
import ConnectionPage from './ConnectionPage.vue'
import { PortalConnection, PortalOutlook, PortalSites } from './services.js'

const props = defineProps<{ kind: 'server' | 'companion'; token: TokenSource; base?: string }>()

const base = props.base ?? (props.kind === 'server' ? '/api/weather/gecko-weather' : '/api/weather-companion/gecko-weather')
const outlook = props.kind === 'server'
  ? new PortalOutlook(new Calls(`${base}/ownoutlook`, props.token))
  : new PortalOutlook(new Calls(`${base}/weatheroutlook`, props.token), new Calls(`${base}/stationsite`, props.token))
const sites = props.kind === 'server' ? new PortalSites(new Calls(`${base}/siteadministration`, props.token)) : undefined
const connection = props.kind === 'companion' ? new PortalConnection(new Calls(`${base}/ownconnection`, props.token)) : undefined

const tab = ref<'weather' | 'own'>('weather')
</script>

<template>
  <div>
    <nav class="weather-tabs" aria-label="Wetter">
      <button type="button" class="chip" :aria-pressed="tab === 'weather'" @click="tab = 'weather'">Vorhersage</button>
      <button type="button" class="chip" :aria-pressed="tab === 'own'" @click="tab = 'own'">{{ sites ? 'Meine Standorte' : 'Eigene Verbindung' }}</button>
    </nav>
    <SitesPage v-if="sites && tab === 'own'" :source="sites" embedded />
    <ConnectionPage v-else-if="connection && tab === 'own'" :source="connection" />
    <WeatherPage v-else :outlook="outlook" embedded>
      <template #empty="{ connection }">
        <div role="status">
          <template v-if="sites">
            <p>Sie haben noch keinen Standort angelegt.</p>
            <button type="button" class="btn" @click="tab = 'own'">Standort anlegen</button>
          </template>
          <p v-else>{{ noSites(connection) }}</p>
        </div>
      </template>
      <template #disturbed="{ connection }">
        <button v-if="connection?.own && connection.state === 'REFUSED'" type="button" class="btn small" @click="tab = 'own'">Eigene Verbindung öffnen</button>
      </template>
    </WeatherPage>
  </div>
</template>

<style scoped>
.weather-tabs { display: flex; gap: 8px; margin: 0 0 22px; }
</style>
