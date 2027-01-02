/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * The outlook's metamodel, and reading an answer with it.
 *
 * outlook.ecore is the very file the Java bundle is generated from (org.gecko.weather.outlook),
 * imported raw and registered once in the global EPackage registry (see ../emf.ts).
 */
import type { EClass, EObject, EPackage } from '@emfts/core'
import type { ConnectionInfo, ConnectionState, DayValue, ForecastStation, HourValue, MeasuredPoint, ObservationValue, OutlookSnapshot, OwnAccess, SiteInfo, SourceInfo, StationActivity, StationPlace } from '../contracts.js'
import { date, expect, flag, many, num, one, registerPackage, text } from '../emf.js'

import ecoreXml from '../../../../org.gecko.weather.outlook/model/outlook.ecore?raw'

export { parseDate, rootOf } from '../emf.js'

export const NS_URI = 'https://geckoprojects.org/weather/outlook/1.0'

export function registerOutlookPackage(): EPackage {
  return registerPackage(NS_URI, ecoreXml, 'outlook.ecore')
}

function toHour(o: EObject): HourValue {
  return {
    time: date(o, 'time') ?? new Date(NaN),
    temperature: num(o, 'temperature'),
    dewPoint: num(o, 'dewPoint'),
    cloudCover: num(o, 'cloudCover'),
    precipitation: num(o, 'precipitation'),
    precipitationProbability: num(o, 'precipitationProbability'),
    windSpeed: num(o, 'windSpeed'),
    windGust: num(o, 'windGust'),
    windDirection: num(o, 'windDirection'),
    globalRadiation: num(o, 'globalRadiation'),
    directRadiation: num(o, 'directRadiation'),
    diffuseRadiation: num(o, 'diffuseRadiation'),
    sunElevation: num(o, 'sunElevation'),
    sunAzimuth: num(o, 'sunAzimuth'),
    weatherCode: num(o, 'weatherCode'),
    daylight: flag(o, 'daylight'),
  }
}

function toDay(o: EObject): DayValue {
  return {
    date: text(o, 'date') ?? '',
    temperatureMin: num(o, 'temperatureMin'),
    temperatureMax: num(o, 'temperatureMax'),
    precipitation: num(o, 'precipitation'),
    precipitationProbability: num(o, 'precipitationProbability'),
    sunshineHours: num(o, 'sunshineHours'),
    insolation: num(o, 'insolation'),
    cloudCoverMean: num(o, 'cloudCoverMean'),
    windGustMax: num(o, 'windGustMax'),
    uvIndexMax: num(o, 'uvIndexMax'),
    weatherCode: num(o, 'weatherCode'),
    sunrise: date(o, 'sunrise'),
    sunset: date(o, 'sunset'),
    solarNoon: date(o, 'solarNoon'),
    daylightHours: num(o, 'daylightHours'),
  }
}

function toSource(o: EObject): SourceInfo {
  return {
    quantities: text(o, 'quantities') ?? '',
    providerId: text(o, 'providerId') ?? '',
    productId: text(o, 'productId') ?? '',
    location: text(o, 'location') ?? '',
    stationId: text(o, 'stationId'),
    distanceMeters: num(o, 'distanceMeters'),
    issuedAt: date(o, 'issuedAt'),
  }
}

function toStation(o: EObject): ForecastStation {
  return {
    providerId: text(o, 'providerId') ?? '',
    productId: text(o, 'productId') ?? '',
    stationId: text(o, 'stationId') ?? '',
    name: text(o, 'name'),
    distanceMeters: num(o, 'distanceMeters'),
    issuedAt: date(o, 'issuedAt'),
    fetchedAt: date(o, 'fetchedAt'),
    compared: flag(o, 'compared'),
    points: many(o, 'points').map((p) => ({
      time: date(p, 'time') ?? new Date(NaN),
      temperature: num(p, 'temperature'),
      globalRadiation: num(p, 'globalRadiation'),
    })),
  }
}

function toMeasured(o: EObject): MeasuredPoint {
  return {
    time: date(o, 'time') ?? new Date(NaN),
    temperature: num(o, 'temperature'),
    humidity: num(o, 'humidity'),
    windSpeed: num(o, 'windSpeed'),
    windGust: num(o, 'windGust'),
    windDirection: num(o, 'windDirection'),
    globalRadiation: num(o, 'globalRadiation'),
  }
}

function toObservation(o: EObject): ObservationValue {
  return {
    time: date(o, 'time') ?? new Date(NaN),
    providerId: text(o, 'providerId') ?? '',
    productId: text(o, 'productId') ?? '',
    stationId: text(o, 'stationId'),
    temperature: num(o, 'temperature'),
    humidity: num(o, 'humidity'),
    windSpeed: num(o, 'windSpeed'),
    windGust: num(o, 'windGust'),
    windDirection: num(o, 'windDirection'),
    globalRadiation: num(o, 'globalRadiation'),
    uvIndex: num(o, 'uvIndex'),
    rainTotal: num(o, 'rainTotal'),
    batteryLevel: num(o, 'batteryLevel'),
    capacitorVoltage: num(o, 'capacitorVoltage'),
    signalStrength: num(o, 'signalStrength'),
  }
}

/** The `Outlook` EObject as the plain values the contract speaks */
export function toSnapshot(outlook: EObject): OutlookSnapshot {
  expect(outlook, 'Outlook')
  const today = one(outlook, 'today')
  const observation = one(outlook, 'observation')
  return {
    siteId: text(outlook, 'siteId') ?? '',
    siteName: text(outlook, 'siteName') ?? text(outlook, 'siteId') ?? '',
    latitude: num(outlook, 'latitude'),
    longitude: num(outlook, 'longitude'),
    timeZone: text(outlook, 'timeZone') ?? 'UTC',
    generatedAt: date(outlook, 'generatedAt'),
    fetchedAt: date(outlook, 'fetchedAt'),
    hours: many(outlook, 'hours').map(toHour),
    today: today ? toDay(today) : undefined,
    days: many(outlook, 'days').map(toDay),
    sources: many(outlook, 'sources').map(toSource),
    stations: many(outlook, 'stations').map(toStation),
    observation: observation ? toObservation(observation) : undefined,
    measured: many(outlook, 'measured').map(toMeasured),
  }
}

/** The `SiteDirectory` EObject as a list */
const CONNECTIONS: ConnectionState[] = ['PENDING', 'CONNECTED', 'FAILED', 'REFUSED']

export function toConnection(from: EObject): ConnectionState | undefined {
  return CONNECTIONS.find((c) => c === text(from, 'connection'))
}

function toConnectionInfo(site: EObject): ConnectionInfo | undefined {
  const state = toConnection(site)
  return state && { state, own: flag(site, 'ownConnection'), lastContact: date(site, 'lastContact'), keptUntil: date(site, 'keptUntil') }
}

export function toStationPlace(directory: EObject): StationPlace | undefined {
  const name = text(directory, 'stationName')
  const siteId = text(directory, 'stationSiteId')
  return siteId ? { name: name ?? 'Eigene Wetterstation', siteId, chosen: flag(directory, 'stationChosen'), activity: text(directory, 'stationActivity') as StationActivity | undefined, lastSeen: date(directory, 'stationLastSeen') } : undefined
}

export function toSites(directory: EObject): SiteInfo[] {
  expect(directory, 'SiteDirectory')
  return many(directory, 'sites').map((o) => ({
    id: text(o, 'id') ?? '',
    name: text(o, 'name') ?? text(o, 'id') ?? '',
    latitude: num(o, 'latitude'),
    longitude: num(o, 'longitude'),
    timeZone: text(o, 'timeZone') ?? 'UTC',
    connection: toConnectionInfo(o),
  }))
}

export function toOwnAccess(access: EObject): OwnAccess {
  expect(access, 'Access')
  return { clientId: text(access, 'clientId'), connection: toConnection(access), lastContact: date(access, 'lastContact'), keptUntil: date(access, 'keptUntil') }
}

/** What goes to the companion; in the body, for the address of a request is what gateways log */
export function fromAccess(clientId: string, secret: string): EObject {
  const pkg = registerOutlookPackage()
  const access = pkg.getEFactoryInstance().create(pkg.getEClassifier('Access') as EClass)
  access.eSet(access.eClass().getEStructuralFeature('clientId')!, clientId)
  access.eSet(access.eClass().getEStructuralFeature('secret')!, secret)
  return access
}
