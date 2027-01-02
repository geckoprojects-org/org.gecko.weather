/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
import { BasicResourceSet, URI, XMIResource, XMIResourceFactory, type EObject } from '@emfts/core'
import { describe, expect, it } from 'vitest'
import { MAX_SITES, Refusal } from '../src/contracts.js'
import { SampleSiteAdministration } from '../src/sites.ddsr/SampleSiteAdministration.js'
import { fromPlace, fromPlaceName, fromWanted, refusalOf, registerWeatherPackage, rootsOf, toOwnSite, toPlace } from '../src/sites.ddsr/model.js'
import { distanceText, parsePlace, placeLabel, problemText, stationName } from '../src/view.sites/sites.js'

/** As the Java server writes it */
const SITE = `<?xml version="1.0" encoding="UTF-8"?>
<weather:Site xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance" xmlns:weather="https://geckoprojects.org/weather/1.0" id="679f" name="Hafen Süd" timeZone="Europe/Berlin" registeredAt="2026-12-28T17:03:05.468604585Z">
  <position latitude="53.55" longitude="9.99"/>
  <bindings xsi:type="weather:StationBinding" providerId="dwd" productId="MOSMIX_L" origin="MANUAL" distanceMeters="9289.5" resolvedAt="2026-12-28T17:03:05.476464906Z">
    <station id="10147" name="HAMBURG-FU.">
      <position latitude="53.63" longitude="10.0" elevation="11.0"/>
    </station>
  </bindings>
</weather:Site>`

function load(xml: string): EObject[] {
  registerWeatherPackage()
  const set = new BasicResourceSet()
  set.getResourceFactoryRegistry().getExtensionToFactoryMap().set('xmi', new XMIResourceFactory())
  const resource = set.createResource(URI.createURI('answer.xmi')) as XMIResource
  resource.loadFromString(xml)
  return Array.from(resource.getContents()) as EObject[]
}

function xml(o: EObject): string {
  const resource = new XMIResource(URI.createURI('body.xmi'))
  resource.getContents().add(o)
  return resource.saveToString()
}

describe('sites model', () => {
  it('reads a site with the station chosen for it', () => {
    expect(rootsOf(load(SITE), 'Site').map(toOwnSite)).toEqual([
      { id: '679f', name: 'Hafen Süd', latitude: 53.55, longitude: 9.99, stationFixed: true, station: { id: '10147', name: 'HAMBURG-FU.', distanceMeters: 9289.5 }, added: [] },
    ])
    const two = SITE.replace('</weather:Site>', '<bindings xsi:type="weather:StationBinding" providerId="dwd" productId="MOSMIX_L" origin="MANUAL" rank="1" distanceMeters="15000"><station id="10471" name="LEIPZIG"/></bindings></weather:Site>')
    expect(toOwnSite(load(two)[0])).toMatchObject({ station: { id: '10147' }, added: [{ id: '10471', name: 'LEIPZIG', distanceMeters: 15000 }] })
    expect(toOwnSite(load(SITE.replace(' origin="MANUAL"', ''))[0]).stationFixed).toBe(false)
  })

  it('reads places and asks for them by name', () => {
    const place = '<weather:Place xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:weather="https://geckoprojects.org/weather/1.0" name="Löbichau" region="Altenburger Land, Thüringen"><position latitude="50.8938" longitude="12.2637"/></weather:Place>'
    const [found] = rootsOf(load(place), 'Place').map(toPlace)
    expect(found).toEqual({ name: 'Löbichau', region: 'Altenburger Land, Thüringen', latitude: 50.8938, longitude: 12.2637 })
    expect(placeLabel(found)).toBe('Löbichau (Altenburger Land, Thüringen)')
    expect(xml(fromPlaceName('Löbichau'))).toMatch(/Place[^>]*name="Löbichau"/)
  })

  it('takes no answer as an empty list and refuses another class', () => {
    expect(rootsOf(undefined, 'Site')).toEqual([])
    expect(rootsOf('', 'Site')).toEqual([])
    expect(() => rootsOf(load(SITE), 'StationBinding')).toThrow('StationBinding')
  })

  it('sends name and position as model objects', () => {
    expect(xml(fromPlace(53.55, 9.99))).toMatch(/GeoPosition[^>]*latitude="53.55" longitude="9.99"/)
    const wanted = xml(fromWanted('Hafen <Süd>', 53.55, -9.5))
    expect(wanted).toContain('name="Hafen &lt;Süd')
    expect(wanted).toMatch(/<position[^>]*latitude="53.55" longitude="-9.5"/)
  })

  it('knows why the server refused', () => {
    const failed = (status: string, body: string) => refusalOf(new Error(`REST call failed: ${status} — http://x/create?stationId=\n${body}`))
    expect(failed('500 Internal Server Error', 'LIMIT: no more than 10 sites')).toMatchObject({ reason: 'LIMIT' })
    expect(failed('500 ', 'Unknown site: abc')).toMatchObject({ reason: 'UNKNOWN_SITE' })
    expect(failed('401 Unauthorized', '')).toMatchObject({ reason: 'SIGNED_OUT' })
    expect(failed('403 Forbidden', 'sites needs weather-user')).toMatchObject({ reason: 'NOT_ALLOWED' })
    const other = new Error('REST call failed: 500 — http://x\nfailure 4711')
    expect(refusalOf(other)).toBe(other)
  })
})

describe('sites view helpers', () => {
  it('reads coordinates the way people paste them', () => {
    const dresden = { latitude: 51.05, longitude: 13.74 }
    for (const s of ['51.05, 13.74', '51.05,13.74', ' 51.05 13.74 ', '51.05;13.74', '51.05°, 13.74°', '51,05; 13,74', '51,05 13,74', '51,05, 13,74']) {
      expect(parsePlace(s), s).toEqual(dresden)
    }
    expect(parsePlace('-33.9, -70')).toEqual({ latitude: -33.9, longitude: -70 })
    expect(parsePlace('51, 13')).toEqual({ latitude: 51, longitude: 13 })
    for (const s of ['', 'Dresden', '51.05', '51,05', '91, 13', '51, 181', '51.05, 13.74, 5']) {
      expect(parsePlace(s), s).toBeUndefined()
    }
  })

  it('says distances and refusals in words', () => {
    expect(stationName('BAD KÖSTRITZ/GERA')).toBe('Bad Köstritz/Gera')
    expect(stationName('Gera-Leumnitz')).toBe('Gera-Leumnitz')
    expect(distanceText(440.4)).toBe('440 m')
    expect(distanceText(9289)).toBe('9,3 km')
    expect(problemText(new Refusal('LIMIT'))).toContain(String(MAX_SITES))
  })
})

describe('example sites', () => {
  it('behave like the server', async () => {
    const s = new SampleSiteAdministration()
    for (let i = 1; i < MAX_SITES; i++) await s.create(`Ort ${i}`, 51, 13, '')
    await expect(s.create('zu viel', 51, 13, '')).rejects.toMatchObject({ reason: 'LIMIT' })
    const [first] = await s.sites()
    expect((await s.assignStation(first.id, 'B002')).stationFixed).toBe(true)
    expect((await s.assignStation(first.id, '')).stationFixed).toBe(false)
    await s.addStation(first.id, 'B002')
    expect((await s.assignStation(first.id, 'B002')).added).toEqual([])
    await s.remove(first.id)
    await expect(s.rename(first.id, 'x')).rejects.toMatchObject({ reason: 'UNKNOWN_SITE' })
  })
})
