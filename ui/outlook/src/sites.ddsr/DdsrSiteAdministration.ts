/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * The site administration, found and called through the service registry — the Java component in
 * org.gecko.weather.tenant. Places go as model objects and so in the body of a request: the address
 * of a request is what gateways log. The login is the gateway's; no token passes through here.
 */
import { DdsrClientImpl, type ServiceLocator } from '@ddsr/client'
import { RestFlavorPlugin } from '@ddsr/flavor-rest'
import type { OwnSite, PlaceInfo, SiteAdministration, StationInfo } from '../contracts.js'
import { fromPlace, fromPlaceName, fromWanted, refusalOf, registerWeatherPackage, rootsOf, toOwnSite, toPlace, toStation } from './model.js'

/** The contract's name in the broker's catalog — the Java interface's simple name */
export const CONTRACT = 'SiteAdministration'

export class DdsrSiteAdministration implements SiteAdministration {
  readonly examples = false
  private client: DdsrClientImpl | undefined
  private locator: ServiceLocator | undefined

  constructor(private readonly brokerUrl: string) {}

  origin(): string {
    return `${CONTRACT} über ${this.brokerUrl}`
  }

  async available(): Promise<boolean> {
    return !!(await this.find().catch(() => undefined))
  }

  async sites(): Promise<OwnSite[]> {
    return rootsOf(await this.call('sites'), 'Site').map(toOwnSite)
  }

  async findPlaces(name: string, max: number): Promise<PlaceInfo[]> {
    return rootsOf(await this.call('findPlaces', { wanted: fromPlaceName(name), max }), 'Place').map(toPlace)
  }

  async propose(latitude: number, longitude: number, max: number): Promise<StationInfo[]> {
    return rootsOf(await this.call('propose', { place: fromPlace(latitude, longitude), max }), 'StationBinding').map(toStation)
  }

  async create(name: string, latitude: number, longitude: number, stationId: string): Promise<OwnSite> {
    return this.site('create', { wanted: fromWanted(name, latitude, longitude), stationId })
  }

  async rename(siteId: string, name: string): Promise<OwnSite> {
    return this.site('rename', { siteId, name })
  }

  async assignStation(siteId: string, stationId: string): Promise<OwnSite> {
    return this.site('assignStation', { siteId, stationId })
  }

  async addStation(siteId: string, stationId: string): Promise<OwnSite> {
    return this.site('addStation', { siteId, stationId })
  }

  async dropStation(siteId: string, stationId: string): Promise<OwnSite> {
    return this.site('dropStation', { siteId, stationId })
  }

  async remove(siteId: string): Promise<void> {
    await this.call('remove', { siteId })
  }

  private async site(operation: string, args: Record<string, unknown>): Promise<OwnSite> {
    const [site] = rootsOf(await this.call(operation, args), 'Site')
    if (!site) throw new Error(`${CONTRACT} hat keinen Standort geantwortet`)
    return toOwnSite(site)
  }

  private async call(operation: string, args?: Record<string, unknown>): Promise<unknown> {
    registerWeatherPackage()
    const locator = await this.find()
    if (!locator) throw new Error(`Kein Anbieter für ${CONTRACT} beim Broker angemeldet`)
    try {
      return await locator.invoke(operation, args)
    } catch (e) {
      throw refusalOf(e)
    }
  }

  private async find(): Promise<ServiceLocator | undefined> {
    if (this.locator) return this.locator
    this.client ??= DdsrClientImpl.create({
      brokerUrl: this.brokerUrl,
      flavorPlugins: [new RestFlavorPlugin()],
      originLabel: 'weather-sites-ui',
      providerHeartbeatSeconds: 0,
    })
    return (this.locator = (await this.client.consumer.findOne(CONTRACT)) ?? undefined)
  }

  async close(): Promise<void> {
    const client = this.client
    this.client = undefined
    this.locator = undefined
    await client?.close()
  }
}
