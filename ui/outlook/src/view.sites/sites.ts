/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/** What the sites view needs beside its service: reading coordinates, saying distances and refusals. */
import { MAX_ADDED_STATIONS, MAX_SITES, Refusal, type PlaceInfo, type RefusalReason } from '../contracts.js'

/**
 * Coordinates as people paste them from a map: "51.05, 13.74", "51.05 13.74", with a decimal comma
 * "51,05; 13,74" or "51,05 13,74", with or without a degree sign. Undefined when they are none.
 */
export function parsePlace(input: string): { latitude: number; longitude: number } | undefined {
  const s = input.replace(/°/g, '').trim()
  // two numbers with a dot, or whole ones, then a separator — else commas are decimal
  const parts =
    /^([+-]?\d+(?:\.\d+)?)\s*[,;\s]\s*([+-]?\d+(?:\.\d+)?)$/.exec(s) ??
    /^([+-]?\d+,\d+)\s*(?:[;\s]|,\s)\s*([+-]?\d+,\d+)$/.exec(s)
  if (!parts) return undefined
  // "51,05" alone is one number with a decimal comma, not two whole ones
  if (/^[+-]?\d+,\d+$/.test(s)) return undefined
  const [latitude, longitude] = [parts[1], parts[2]].map((p) => Number(p.replace(',', '.')))
  return Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180 ? { latitude, longitude } : undefined
}

export function placeText(latitude: number, longitude: number): string {
  return `${latitude.toFixed(4)}, ${longitude.toFixed(4)}`
}

export function distanceText(meters: number | undefined): string {
  if (meters === undefined) return ''
  if (meters < 1000) return `${Math.round(meters)} m`
  return `${(meters / 1000).toLocaleString('de-DE', { maximumFractionDigits: 1 })} km`
}

/** "GERA" → "Gera"; the DWD's list shouts. What is not all capitals stays as it is */
export function stationName(name: string): string {
  return name !== name.toUpperCase() ? name : name.toLowerCase().replace(/(^|[^\p{L}])(\p{L})/gu, (_, before, letter) => before + letter.toUpperCase())
}

/** "Löbichau (Altenburger Land, Thüringen)" */
export function placeLabel(place: PlaceInfo): string {
  return place.region ? `${place.name} (${place.region})` : place.name
}

const TEXTS: Record<RefusalReason, string> = {
  ACCESS: 'Bitte Client-Id und Geheimnis genau so eingeben, wie das Portal des Wetterservers sie anzeigt.',
  IN_USE: 'Dieser Zugang wird hier schon verwendet. Bitte legen Sie am Portal des Wetterservers einen weiteren an.',
  FULL: 'Hier sind keine weiteren eigenen Verbindungen möglich. Bitte wenden Sie sich an den Betreiber.',
  NAME: 'Bitte einen Namen mit 1 bis 100 Zeichen angeben.',
  POSITION: 'Diese Koordinaten gibt es nicht.',
  STATION: 'Diese Station gibt es nicht.',
  STATION_LIMIT: `Mehr als ${MAX_ADDED_STATIONS} weitere Stationen je Standort sind nicht möglich.`,
  NOT_COVERED: 'In der Nähe dieses Ortes hat der DWD keine Station.',
  LIMIT: `Mehr als ${MAX_SITES} Standorte sind nicht möglich.`,
  NOT_READY: 'Der Wetterserver lädt noch die Liste der Stationen. Bitte gleich noch einmal versuchen.',
  UNKNOWN_SITE: 'Diesen Standort gibt es nicht mehr.',
  SIGNED_OUT: 'Bitte neu anmelden.',
  NOT_ALLOWED: 'Mit diesem Konto lassen sich keine Standorte pflegen.',
}

/** @param notAllowed what a missing role means where it is not about maintaining sites */
export function problemText(error: unknown, notAllowed = TEXTS.NOT_ALLOWED): string {
  if (error instanceof Refusal) return error.reason === 'NOT_ALLOWED' ? notAllowed : TEXTS[error.reason]
  console.warn('sites: Aufruf fehlgeschlagen', error)
  return 'Der Wetterserver ist gerade nicht erreichbar.'
}
