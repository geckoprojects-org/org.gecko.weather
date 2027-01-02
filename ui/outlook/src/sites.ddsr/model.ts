/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * The weather metamodel — weather.ecore from org.gecko.weather.model, imported raw — as far as the
 * site administration speaks it: sites, positions and station bindings.
 */
import type { EClass, EObject, EPackage } from '@emfts/core'
import { Refusal, type OwnSite, type PlaceInfo, type RefusalReason, type StationInfo } from '../contracts.js'
import { many, num, one, registerPackage, text } from '../emf.js'

import ecoreXml from '../../../../org.gecko.weather.model/model/weather.ecore?raw'

export const NS_URI = 'https://geckoprojects.org/weather/1.0'

export function registerWeatherPackage(): EPackage {
  return registerPackage(NS_URI, ecoreXml, 'weather.ecore')
}

/** A list answer: nothing, one object or several roots */
export function rootsOf(answer: unknown, eClass: string): EObject[] {
  const all = answer == null || answer === '' ? [] : Array.isArray(answer) ? answer : [answer]
  for (const o of all) {
    if (typeof o !== 'object' || !('eClass' in o) || (o as EObject).eClass().getName() !== eClass) {
      throw new Error(`Antwort ist kein ${eClass}`)
    }
  }
  return all as EObject[]
}

export function toStation(binding: EObject): StationInfo {
  const station = one(binding, 'station')
  const id = (station && text(station, 'id')) ?? ''
  return { id, name: (station && text(station, 'name')) ?? id, distanceMeters: num(binding, 'distanceMeters') }
}

export function toOwnSite(site: EObject): OwnSite {
  const position = one(site, 'position')
  // the site's own first, then those added
  const [binding, ...added] = many(site, 'bindings').filter((b) => b.eClass().getName() === 'StationBinding')
  return {
    id: text(site, 'id') ?? '',
    name: text(site, 'name') ?? text(site, 'id') ?? '',
    latitude: (position && num(position, 'latitude')) ?? NaN,
    longitude: (position && num(position, 'longitude')) ?? NaN,
    station: binding ? toStation(binding) : undefined,
    stationFixed: !!binding && text(binding, 'origin') === 'MANUAL',
    added: added.map(toStation),
  }
}

export function toPlace(place: EObject): PlaceInfo {
  const position = one(place, 'position')
  return {
    name: text(place, 'name') ?? '',
    region: text(place, 'region') ?? '',
    latitude: (position && num(position, 'latitude')) ?? NaN,
    longitude: (position && num(position, 'longitude')) ?? NaN,
  }
}

function create(eClass: string): EObject {
  const pkg = registerWeatherPackage()
  return pkg.getEFactoryInstance().create(pkg.getEClassifier(eClass) as EClass)
}

function set(o: EObject, name: string, v: unknown): void {
  o.eSet(o.eClass().getEStructuralFeature(name)!, v)
}

export function fromPlace(latitude: number, longitude: number): EObject {
  const position = create('GeoPosition')
  set(position, 'latitude', latitude)
  set(position, 'longitude', longitude)
  return position
}

/** What is looked for; in the body, for the address of a request is what gateways log */
export function fromPlaceName(name: string): EObject {
  const place = create('Place')
  set(place, 'name', name)
  return place
}

/** Name and position, all the server reads of a wanted site */
export function fromWanted(name: string, latitude: number, longitude: number): EObject {
  const site = create('Site')
  set(site, 'name', name)
  set(site, 'position', fromPlace(latitude, longitude))
  return site
}

const REASONS: RefusalReason[] = ['ACCESS', 'IN_USE', 'FULL', 'NAME', 'POSITION', 'STATION', 'STATION_LIMIT', 'NOT_COVERED', 'LIMIT', 'NOT_READY']

/**
 * The client reports a failed call as "REST call failed: <status> … — <url>", then the body on a line
 * of its own. The body begins with the reason; anything else stays the error it is.
 */
export function refusalOf(error: unknown): unknown {
  const message = error instanceof Error ? error.message : ''
  const failed = /^REST call failed: (\d{3})[^\n]*\n?([\s\S]*)$/.exec(message)
  return (failed && refusalFor(Number(failed[1]), failed[2])) ?? error
}

/** What the server's answer to a refused call says, or undefined when it is a failure of another kind */
export function refusalFor(status: number, body: string): Refusal | undefined {
  if (status === 401) return new Refusal('SIGNED_OUT')
  if (status === 403) return new Refusal('NOT_ALLOWED')
  if (body.startsWith('Unknown site')) return new Refusal('UNKNOWN_SITE')
  const reason = REASONS.find((r) => body.startsWith(`${r}: `))
  return reason && new Refusal(reason)
}
