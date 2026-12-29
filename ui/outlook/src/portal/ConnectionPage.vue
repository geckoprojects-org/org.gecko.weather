<script setup lang="ts">
/**
 * The person's own connection of a companion: an access created at the weather server's portal, given
 * here once. The secret is never shown again, so what is there can only be replaced or removed.
 */
import { onBeforeUnmount, onMounted, ref } from 'vue'
import type { OwnAccess, OwnConnection } from '../contracts.js'
import { problemText } from '../view.sites/sites.js'

const POLL_MS = 3_000
const POLLS = 20

const props = defineProps<{ source: OwnConnection }>()

const access = ref<OwnAccess>()
const clientId = ref('')
const secret = ref('')
const editing = ref(false)
const asking = ref(false)
const busy = ref(false)
const problem = ref('')
let timer: number | undefined
let polls = 0

const STATES = {
  PENDING: 'wird verbunden …',
  CONNECTED: 'verbunden',
  FAILED: 'keine Verbindung: Der Wetterserver ist nicht erreichbar oder lehnt den Zugang ab',
} as const

async function run(action: () => Promise<OwnAccess>): Promise<void> {
  window.clearTimeout(timer)
  busy.value = true
  problem.value = ''
  try {
    access.value = await action()
    // the first round takes a moment
    if (access.value.connection === 'PENDING' && polls++ < POLLS) timer = window.setTimeout(() => void load(), POLL_MS)
    else polls = 0
  } catch (e) {
    problem.value = problemText(e, 'Mit diesem Konto lässt sich hier keine eigene Verbindung einrichten.')
  } finally {
    busy.value = false
  }
}

const load = () => run(() => props.source.access())

async function connect(): Promise<void> {
  polls = 0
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
onBeforeUnmount(() => window.clearTimeout(timer))
</script>

<template>
  <section>
    <p class="dim">
      Hier verbinden Sie Ihre eigenen Standorte vom Wetterserver. Nur Sie sehen sie, zusätzlich zu den gemeinsamen Standorten.
    </p>
    <p v-if="problem" class="problem" role="alert">{{ problem }}</p>

    <div v-if="access?.clientId && !editing" class="box">
      <p class="state" role="status">Zugang <b>{{ access.clientId }}</b><br /><span :class="access.connection === 'FAILED' ? 'problem' : 'dim'">{{ STATES[access.connection ?? 'PENDING'] }}</span></p>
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
