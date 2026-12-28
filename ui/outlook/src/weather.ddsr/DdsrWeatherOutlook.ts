/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * The weather outlook, found and called through the service registry.
 *
 * The provider is the Java component in org.gecko.weather.outlook, exported through the Remote
 * Service Admin of Fennec Services. Nothing here knows where it runs: the broker's lookup answer
 * carries its endpoint, and the REST flavor plugin calls it there. In xdp-ui this class becomes a
 * tsm component (`@component({ service: [XDP_WEATHER_OUTLOOK] })`) in its own bundle, exactly like
 * datasource.ddsr; the broker URL then comes from the configuration model.
 */
import { DdsrClientImpl, type ServiceLocator } from '@ddsr/client'
import { RestFlavorPlugin } from '@ddsr/flavor-rest'
import type { ConnectionState, OutlookSnapshot, SiteInfo, WeatherOutlook } from '../contracts.js'
import { registerOutlookPackage, rootOf, toConnection, toSites, toSnapshot } from './model.js'

/**
 * The contracts' names in the broker's catalog — the Java interfaces' simple names. A weather server
 * answers with the sites of the person signed in (`OwnOutlook`), a companion with all it has; both
 * have the same operations and answers.
 */
export const CONTRACTS = ['OwnOutlook', 'WeatherOutlook']

export class DdsrWeatherOutlook implements WeatherOutlook {
  readonly examples = false
  private client: DdsrClientImpl | undefined
  private contract = 'WeatherOutlook'
  private state: ConnectionState | undefined
  private locator: ServiceLocator | undefined

  constructor(private readonly brokerUrl: string) {}

  origin(): string {
    return `${this.contract} über ${this.brokerUrl}`
  }

  async sites(): Promise<SiteInfo[]> {
    registerOutlookPackage()
    const directory = rootOf(await (await this.find()).invoke('sites'), this.contract)
    this.state = toConnection(directory)
    return toSites(directory)
  }

  connection(): ConnectionState | undefined {
    return this.state
  }

  async outlook(siteId: string): Promise<OutlookSnapshot> {
    registerOutlookPackage()
    return toSnapshot(rootOf(await (await this.find()).invoke('outlook', { siteId }), this.contract))
  }

  /** The locator, looked up once; it follows the provider on its own */
  private async find(): Promise<ServiceLocator> {
    if (this.locator) return this.locator
    this.client ??= DdsrClientImpl.create({
      brokerUrl: this.brokerUrl,
      flavorPlugins: [new RestFlavorPlugin()],
      originLabel: 'weather-outlook-ui',
      // a pure consumer: no provider heartbeats to send
      providerHeartbeatSeconds: 0,
    })
    for (const contract of CONTRACTS) {
      const locator = await this.client.consumer.findOne(contract)
      if (locator) {
        this.contract = contract
        return (this.locator = locator)
      }
    }
    throw new Error('Kein Anbieter für die Vorhersage beim Broker angemeldet')
  }

  async close(): Promise<void> {
    const client = this.client
    this.client = undefined
    this.locator = undefined
    await client?.close()
  }
}
