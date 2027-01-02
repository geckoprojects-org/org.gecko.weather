/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/** Made-up sites for `?examples`; they last for the session and refuse what the server would. */
import { MAX_ADDED_STATIONS, MAX_SITES, Refusal, type OwnSite, type PlaceInfo, type SiteAdministration, type StationInfo } from '../contracts.js'

const STATIONS: StationInfo[] = [
  { id: 'B001', name: 'BEISPIELSTADT', distanceMeters: 1200 },
  { id: 'B002', name: 'BEISPIELBERG', distanceMeters: 8700 },
  { id: 'B003', name: 'BEISPIELHAFEN', distanceMeters: 14300 },
]

const PLACES: PlaceInfo[] = [
  { name: 'Beispielstadt', region: 'Musterland', latitude: 51.05, longitude: 13.74 },
  { name: 'Beispielberg', region: 'Beispielstadt, Musterland', latitude: 51.1, longitude: 13.8 },
]

export class SampleSiteAdministration implements SiteAdministration {
  readonly examples = true
  private next = 2
  private stored: OwnSite[] = [
    { id: 'beispiel-1', name: 'Beispielstandort', latitude: 51.05, longitude: 13.74, station: STATIONS[0], stationFixed: false, added: [] },
  ]

  origin(): string {
    return 'Beispieldaten'
  }

  async available(): Promise<boolean> {
    return true
  }

  async sites(): Promise<OwnSite[]> {
    return this.stored.map((s) => ({ ...s }))
  }

  async findPlaces(name: string, max: number): Promise<PlaceInfo[]> {
    return PLACES.filter((p) => p.name.toLowerCase().startsWith(name.trim().toLowerCase())).slice(0, max)
  }

  async propose(_latitude: number, _longitude: number, max: number): Promise<StationInfo[]> {
    return STATIONS.slice(0, max)
  }

  async create(name: string, latitude: number, longitude: number, stationId: string): Promise<OwnSite> {
    if (this.stored.length >= MAX_SITES) throw new Refusal('LIMIT')
    const site: OwnSite = { id: `beispiel-${this.next++}`, name, latitude, longitude, ...chosen(stationId), added: [] }
    this.stored.push(site)
    return { ...site }
  }

  async rename(siteId: string, name: string): Promise<OwnSite> {
    return { ...Object.assign(this.get(siteId), { name }) }
  }

  async assignStation(siteId: string, stationId: string): Promise<OwnSite> {
    const site = Object.assign(this.get(siteId), chosen(stationId))
    site.added = site.added.filter((s) => s.id !== site.station?.id)
    return { ...site }
  }

  async addStation(siteId: string, stationId: string): Promise<OwnSite> {
    const site = this.get(siteId)
    const station = STATIONS.find((s) => s.id === stationId)
    if (!station) throw new Refusal('STATION')
    if (site.added.length >= MAX_ADDED_STATIONS) throw new Refusal('STATION_LIMIT')
    site.added = [...site.added, station]
    return { ...site }
  }

  async dropStation(siteId: string, stationId: string): Promise<OwnSite> {
    const site = this.get(siteId)
    site.added = site.added.filter((s) => s.id !== stationId)
    return { ...site }
  }

  async remove(siteId: string): Promise<void> {
    this.get(siteId)
    this.stored = this.stored.filter((s) => s.id !== siteId)
  }

  private get(siteId: string): OwnSite {
    const site = this.stored.find((s) => s.id === siteId)
    if (!site) throw new Refusal('UNKNOWN_SITE')
    return site
  }
}

function chosen(stationId: string): Pick<OwnSite, 'station' | 'stationFixed'> {
  if (!stationId) return { station: STATIONS[0], stationFixed: false }
  const station = STATIONS.find((s) => s.id === stationId)
  if (!station) throw new Refusal('STATION')
  return { station, stationFixed: true }
}
