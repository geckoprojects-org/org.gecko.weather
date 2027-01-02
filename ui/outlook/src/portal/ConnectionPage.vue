<script setup lang="ts">
/**
 * The person's own connection of a companion: an access created at the weather server's portal, given
 * here once. The secret is never shown again, so what is there can only be replaced or removed.
 */
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import type { OwnAccess, OwnConnection } from '../contracts.js'
import { problemText } from '../view.sites/sites.js'
import { connectionProblem, dayAndTime } from '../view.weather/weather.js'

/** While it is being connected, and this many times */
const FIRST_MS = 3_000
const FIRST_TRIES = 20
/** As long as the page is open; the companion itself asks the weather server no more often than this */
const REFRESH_MS = 30_000

const NOT_ALLOWED = 'Mit diesem Konto lässt sich hier keine eigene Verbindung einrichten.'

const props = defineProps<{ source: OwnConnection }>()

const access = ref<OwnAccess>()
const clientId = ref('')
const secret = ref('')
const editing = ref(false)
const asking = ref(false)
const busy = ref(false)
const problem = ref('')
let timer: number | undefined
let tries = 0
let gone = false

const disturbed = computed(() => connectionProblem({ state: access.value?.connection ?? 'PENDING', own: true }))
const fine = computed(() => (access.value?.connection === 'CONNECTED' ? 'verbunden' : 'wird verbunden …'))

async function run(action: () => Promise<OwnAccess>): Promise<void> {
  window.clearTimeout(timer)
  busy.value = true
  problem.value = ''
  try {
    access.value = await action()
  } catch (e) {
    problem.value = problemText(e, NOT_ALLOWED)
  } finally {
    busy.value = false
    again()
  }
}

/** The access can end at the server at any time, and who has the page open should see it */
function again(): void {
  window.clearTimeout(timer)
  if (gone) return
  const first = access.value?.connection === 'PENDING' && tries++ < FIRST_TRIES
  if (!first && access.value?.connection !== 'PENDING') tries = 0
  timer = window.setTimeout(() => void refresh(), first ? FIRST_MS : REFRESH_MS)
}

/** Unnoticed: nothing is locked meanwhile, and what the person does in between counts more than the answer */
async function refresh(): Promise<void> {
  if (!busy.value && !editing.value && access.value?.clientId && document.visibilityState === 'visible') {
    const before = access.value
    try {
      const now = await props.source.access()
      if (!busy.value && access.value === before) {
        access.value = now
        problem.value = ''
      }
    } catch (e) {
      if (!busy.value && access.value === before) problem.value = problemText(e, NOT_ALLOWED)
    }
  }
  if (!busy.value) again()
}

const load = () => run(() => props.source.access())

async function connect(): Promise<void> {
  tries = 0
  await run(() => props.source.connect(clientId.value.trim(), secret.value.trim()))
  if (problem.value) return
  secret.value = ''
  editing.value = false
}

async function disconnect(): Promise<void> {
  await run(async () => {
    await props.source.disconnect()
    return {}
  })
  if (!problem.value) asking.value = false
}

function edit(): void {
  clientId.value = access.value?.clientId ?? ''
  secret.value = ''
  asking.value = false
  editing.value = true
}

onMounted(() => void load())
onBeforeUnmount(() => {
  gone = true
  window.clearTimeout(timer)
})
</script>

<template>
  <section>
    <p class="dim">
      Hier verbinden Sie Ihre eigenen Standorte vom Wetterserver. Nur Sie sehen sie, zusätzlich zu den gemeinsamen Standorten.
    </p>
    <p v-if="problem" class="problem" role="alert">{{ problem }}</p>

    <div v-if="access?.clientId && !editing" class="box">
      <p class="state" role="status">Zugang <b>{{ access.clientId }}</b><br /><span :class="disturbed ? 'problem' : 'dim'">{{ disturbed ?? fine }}</span><template v-if="access.lastContact"><br /><span class="dim">Letzter erfolgreicher Abruf: {{ dayAndTime(access.lastContact) }}</span></template></p>
      <p v-if="access.connection === 'REFUSED'" class="dim">Legen Sie am Portal des Wetterservers einen neuen Zugang oder ein neues Geheimnis an und geben Sie es hier mit <b>Zugang ersetzen</b> ein.<template v-if="access.keptUntil"> Ihre gespeicherten Vorhersagen bleiben so lange sichtbar. Am {{ dayAndTime(access.keptUntil) }} werden sie gelöscht, wenn der Zugang bis dahin nicht wieder gilt.</template></p>
      <div v-if="asking" class="actions">
        <span>Verbindung und Ihre hier gespeicherten Vorhersagen löschen?</span>
        <button type="button" class="btn small" :disabled="busy" @click="disconnect()">Ja, löschen</button>
        <button type="button" class="btn small" :disabled="busy" @click="asking = false">Abbrechen</button>
      </div>
      <div v-else class="actions">
        <button type="button" class="btn small" :disabled="busy" @click="edit()">Zugang ersetzen</button>
        <button type="button" class="btn small" :disabled="busy" @click="asking = true">Verbindung löschen</button>
      </div>
    </div>

    <form v-else-if="access" class="box" autocomplete="off" @submit.prevent="connect()">
      <p class="dim">Legen Sie dafür am Portal des Wetterservers einen Zugang an. Client-Id und Geheimnis zeigt es dort einmal an.</p>
      <label>Client-Id
        <input v-model="clientId" type="text" name="weather-client-id" autocomplete="off" spellcheck="false" required maxlength="255" />
      </label>
      <label>Geheimnis
        <input v-model="secret" type="password" name="weather-client-secret" autocomplete="new-password" required maxlength="512" />
        <small>Es wird hier gespeichert und nicht wieder angezeigt.</small>
      </label>
      <div class="actions">
        <button type="submit" class="btn" :disabled="busy || !clientId.trim() || !secret.trim()">Verbinden</button>
        <button v-if="editing" type="button" class="btn" :disabled="busy" @click="editing = false">Abbrechen</button>
      </div>
    </form>
  </section>
</template>

<style scoped>
.box { background: var(--surface); border: 1px solid var(--line); border-radius: 12px; padding: 16px 18px; max-width: 560px; }
.box > p:first-child { margin-top: 0; }
.state { overflow-wrap: anywhere; line-height: 1.6; }
label { display: flex; flex-direction: column; gap: 4px; font-size: 12.5px; color: var(--muted); margin-bottom: 12px; }
label small { font-size: 11.5px; }
input { font: inherit; font-size: 13px; color: var(--ink); background: var(--sunken); border: 1px solid var(--line-2); border-radius: 6px; padding: 6px 8px; min-width: 0; }
.actions { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; font-size: 13.5px; }
.dim { color: var(--muted); font-size: 13.5px; }
.problem { color: var(--crit); font-size: 13.5px; }
</style>
