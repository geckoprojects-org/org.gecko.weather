/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/** Made-up sites for `?examples`; they last for the session and refuse what the server would. */
import { MAX_SITES, Refusal, type OwnSite, type SiteAdministration, type StationInfo } from '../contracts.js'

const STATIONS: StationInfo[] = [
  { id: 'B001', name: 'BEISPIELSTADT', distanceMeters: 1200 },
  { id: 'B002', name: 'BEISPIELBERG', distanceMeters: 8700 },
  { id: 'B003', name: 'BEISPIELHAFEN', distanceMeters: 14300 },
]

export class SampleSiteAdministration implements SiteAdministration {
  readonly examples = true
  private next = 2
  private stored: OwnSite[] = [
    { id: 'beispiel-1', name: 'Beispielstandort', latitude: 51.05, longitude: 13.74, station: STATIONS[0], stationFixed: false },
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

  async propose(_latitude: number, _longitude: number, max: number): Promise<StationInfo[]> {
    return STATIONS.slice(0, max)
  }

  async create(name: string, latitude: number, longitude: number, stationId: string): Promise<OwnSite> {
    if (this.stored.length >= MAX_SITES) throw new Refusal('LIMIT')
    const site: OwnSite = { id: `beispiel-${this.next++}`, name, latitude, longitude, ...chosen(stationId) }
    this.stored.push(site)
    return { ...site }
  }

  async rename(siteId: string, name: string): Promise<OwnSite> {
    return { ...Object.assign(this.get(siteId), { name }) }
  }

  async assignStation(siteId: string, stationId: string): Promise<OwnSite> {
    return { ...Object.assign(this.get(siteId), chosen(stationId)) }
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
