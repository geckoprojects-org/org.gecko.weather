/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/** The page's two sources inside a portal, over {@link Calls}. */
import type { ConnectionState, OutlookSnapshot, OwnAccess, OwnConnection, OwnSite, SiteAdministration, SiteInfo, StationInfo, WeatherOutlook } from '../contracts.js'
import { fromPlace, fromWanted, registerWeatherPackage, rootsOf, toOwnSite, toStation } from '../sites.ddsr/model.js'
import { problemText } from '../view.sites/sites.js'
import { fromAccess, registerOutlookPackage, rootOf, toConnection, toOwnAccess, toSites, toSnapshot } from '../weather.ddsr/model.js'
import type { Calls } from './calls.js'

export class PortalOutlook implements WeatherOutlook {
  readonly examples = false
  private state: ConnectionState | undefined

  constructor(private readonly calls: Calls) {
    registerOutlookPackage()
  }

  origin(): string {
    return 'Wetterserver'
  }

  async sites(): Promise<SiteInfo[]> {
    const directory = rootOf(await this.call('sites'), 'Der Wetterserver')
    this.state = toConnection(directory)
    return toSites(directory)
  }

  connection(): ConnectionState | undefined {
    return this.state
  }

  async outlook(siteId: string): Promise<OutlookSnapshot> {
    return toSnapshot(rootOf(await this.call('outlook', { siteId }), 'Der Wetterserver'))
  }

  /** The weather view shows the message of a failure as it is, so it gets one for people */
  private async call(operation: string, args?: Record<string, string>): Promise<unknown> {
    try {
      return await this.calls.call(operation, args)
    } catch (e) {
      throw new Error(problemText(e, 'Mit diesem Konto ist hier kein Wetter zu sehen.'))
    }
  }
}

export class PortalSites implements SiteAdministration {
  readonly examples = false

  constructor(private readonly calls: Calls) {
    registerWeatherPackage()
  }

  origin(): string {
    return 'Wetterserver'
  }

  async available(): Promise<boolean> {
    return true
  }

  async sites(): Promise<OwnSite[]> {
    return rootsOf(await this.calls.call('sites'), 'Site').map(toOwnSite)
  }

  async propose(latitude: number, longitude: number, max: number): Promise<StationInfo[]> {
    return rootsOf(await this.calls.call('propose', { max }, fromPlace(latitude, longitude)), 'StationBinding').map(toStation)
  }

  async create(name: string, latitude: number, longitude: number, stationId: string): Promise<OwnSite> {
    return this.one('create', { stationId }, fromWanted(name, latitude, longitude))
  }

  async rename(siteId: string, name: string): Promise<OwnSite> {
    return this.one('rename', { siteId, name })
  }

  async assignStation(siteId: string, stationId: string): Promise<OwnSite> {
    return this.one('assignStation', { siteId, stationId })
  }

  async remove(siteId: string): Promise<void> {
    await this.calls.call('remove', { siteId })
  }

  private async one(...call: Parameters<Calls['call']>): Promise<OwnSite> {
    const [site] = rootsOf(await this.calls.call(...call), 'Site')
    if (!site) throw new Error('Der Wetterserver hat keinen Standort geantwortet')
    return toOwnSite(site)
  }
}

export class PortalConnection implements OwnConnection {
  constructor(private readonly calls: Calls) {
    registerOutlookPackage()
  }

  async access(): Promise<OwnAccess> {
    return toOwnAccess(rootOf(await this.calls.call('access'), 'Der Companion'))
  }

  async connect(clientId: string, secret: string): Promise<OwnAccess> {
    return toOwnAccess(rootOf(await this.calls.call('connect', {}, fromAccess(clientId, secret)), 'Der Companion'))
  }

  async disconnect(): Promise<void> {
    await this.calls.call('disconnect')
  }
}
