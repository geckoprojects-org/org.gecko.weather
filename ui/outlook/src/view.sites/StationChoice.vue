<script setup lang="ts">
/** Which station a site reads: the nearest, whichever that is, or a fixed one. Empty means the nearest. */
import type { StationInfo } from '../contracts.js'
import { distanceText } from './sites.js'

defineProps<{ stations: StationInfo[]; group: string }>()
const chosen = defineModel<string>({ required: true })
</script>

<template>
  <fieldset>
    <legend>DWD-Station</legend>
    <label>
      <input v-model="chosen" type="radio" :name="`station-${group}`" value="" />
      <span>Immer die nächste <span class="dim">{{ stations[0] ? `zurzeit ${stations[0].name}, ${distanceText(stations[0].distanceMeters)}` : '' }}</span></span>
    </label>
    <label v-for="s in stations" :key="s.id">
      <input v-model="chosen" type="radio" :name="`station-${group}`" :value="s.id" />
      <span>Fest: {{ s.name }} <span class="dim">{{ distanceText(s.distanceMeters) }}</span></span>
    </label>
  </fieldset>
</template>

<style scoped>
fieldset { border: 0; margin: 0; padding: 0; }
legend { font-size: 12.5px; color: var(--muted); padding: 0 0 6px; }
label { display: flex; gap: 8px; align-items: baseline; padding: 3px 0; font-size: 13.5px; cursor: pointer; }
.dim { color: var(--muted); font-size: 12.5px; }
</style>
