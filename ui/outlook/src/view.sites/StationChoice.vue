<script setup lang="ts">
/**
 * Which station a site reads: the nearest, whichever that is, or a fixed one; empty means the nearest.
 * And which others stand beside it in the picture, to compare.
 */
import { computed } from 'vue'
import { MAX_ADDED_STATIONS, type StationInfo } from '../contracts.js'
import { distanceText, stationName } from './sites.js'

const props = defineProps<{ stations: StationInfo[]; group: string }>()
const chosen = defineModel<string>({ required: true })
const added = defineModel<string[]>('added', { required: true })

const others = computed(() => props.stations.filter((s) => s.id !== (chosen.value || props.stations[0]?.id)))
const full = computed(() => others.value.filter((s) => added.value.includes(s.id)).length >= MAX_ADDED_STATIONS)
</script>

<template>
  <div class="station-choice">
    <fieldset>
      <legend>DWD-Station</legend>
      <label>
        <input v-model="chosen" type="radio" :name="`station-${group}`" value="" />
        <span>Immer die nächste <span class="dim">{{ stations[0] ? `zurzeit ${stationName(stations[0].name)}, ${distanceText(stations[0].distanceMeters)}` : '' }}</span></span>
      </label>
      <label v-for="s in stations" :key="s.id">
        <input v-model="chosen" type="radio" :name="`station-${group}`" :value="s.id" />
        <span>Fest: {{ stationName(s.name) }} <span class="dim">{{ distanceText(s.distanceMeters) }}</span></span>
      </label>
    </fieldset>
    <fieldset v-if="others.length">
      <legend>Zum Vergleich dazu, höchstens {{ MAX_ADDED_STATIONS }}</legend>
      <label v-for="s in others" :key="s.id">
        <input v-model="added" type="checkbox" :value="s.id" :disabled="full && !added.includes(s.id)" />
        <span>{{ stationName(s.name) }} <span class="dim">{{ distanceText(s.distanceMeters) }}</span></span>
      </label>
    </fieldset>
  </div>
</template>

<style scoped>
.station-choice { display: grid; grid-template-columns: repeat(auto-fit, minmax(240px, 1fr)); gap: 12px 24px; }
fieldset { border: 0; margin: 0; padding: 0; min-width: 0; }
legend { font-size: 12.5px; color: var(--muted); padding: 0 0 6px; }
label { display: flex; gap: 8px; align-items: baseline; padding: 3px 0; font-size: 13.5px; cursor: pointer; }
.dim { color: var(--muted); font-size: 12.5px; }
</style>
