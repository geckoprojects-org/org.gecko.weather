/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
import { describe, expect, it } from 'vitest'
import { Calls } from '../src/portal/calls.js'
import { connectionProblem, noSites } from '../src/view.weather/weather.js'
import { PortalConnection, PortalOutlook, PortalSites } from '../src/portal/services.js'

interface Asked { url: string; init: RequestInit }

function server(status: number, body: string, token: string | null = 'T') {
  const asked: Asked[] = []
  const http = (async (url: string, init: RequestInit) => {
    asked.push({ url, init })
    return new Response(status === 204 ? null : body, { status })
  }) as unknown as typeof fetch
  return { asked, calls: new Calls('/api/weather/x', async () => token, http) }
}

const SITE = (id: string) => `<weather:Site id="${id}" name="${id}"><position latitude="51" longitude="13"/></weather:Site>`
const XMI = (inner: string) => `<?xml version="1.0" encoding="UTF-8"?><xmi:XMI xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:weather="https://geckoprojects.org/weather/1.0">${inner}</xmi:XMI>`

describe('calls inside the portal', () => {
  it('carry the token, and the place in the body only', async () => {
    const { asked, calls } = server(200, SITE('a').replace('<weather:Site', '<weather:Site xmlns:weather="https://geckoprojects.org/weather/1.0"'))
    const site = await new PortalSites(calls).create('Hafen Süd', 53.55, 9.99, '')
    expect(site.id).toBe('a')
    expect(asked[0].url).toBe('/api/weather/x/create?stationId=')
    expect(asked[0].init.method).toBe('POST')
    expect(asked[0].init.headers).toMatchObject({ Authorization: 'Bearer T', 'Content-Type': 'application/xml' })
    expect(String(asked[0].init.body)).toContain('latitude="53.55"')
  })

  it('go without a header when nobody is signed in', async () => {
    const { asked, calls } = server(204, '', null)
    expect(await new PortalSites(calls).sites()).toEqual([])
    expect(asked[0].init.headers).not.toHaveProperty('Authorization')
  })

  it('read several sites and encode what goes into the address', async () => {
    const { asked, calls } = server(200, XMI(SITE('a') + SITE('b')))
    expect((await new PortalSites(calls).sites()).map((s) => s.id)).toEqual(['a', 'b'])
    await new PortalSites(calls).rename('a/ü', 'Elbe & Süd').catch(() => undefined)
    expect(new URL(asked[1].url, 'http://x').searchParams.get('name')).toBe('Elbe & Süd')
    expect(new URL(asked[1].url, 'http://x').searchParams.get('siteId')).toBe('a/ü')
  })

  it('say why something was refused', async () => {
    await expect(new PortalSites(server(500, 'LIMIT: no more than 10 sites').calls).create('x', 1, 1, '')).rejects.toMatchObject({ reason: 'LIMIT' })
    await expect(new PortalSites(server(401, '').calls).sites()).rejects.toMatchObject({ reason: 'SIGNED_OUT' })
    await expect(new PortalOutlook(server(403, 'x').calls).sites()).rejects.toThrow('kein Wetter zu sehen')
    await expect(new PortalOutlook(server(404, 'x').calls).sites()).rejects.toThrow('nicht erreichbar')
    await expect(new PortalOutlook(server(200, '<!DOCTYPE html><html></html>').calls).sites()).rejects.toThrow('nicht erreichbar')
  })

  it('tell no connection from no sites', async () => {
    const directory = (a: string) => `<?xml version="1.0" encoding="UTF-8"?><outlook:SiteDirectory xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:outlook="https://geckoprojects.org/weather/outlook/1.0"${a}/>`
    for (const [xml, state] of [[directory(' connection="FAILED"'), 'FAILED'], [directory(' connection="CONNECTED"'), 'CONNECTED'], [directory(''), undefined]] as const) {
      const outlook = new PortalOutlook(server(200, xml).calls)
      expect(await outlook.sites()).toEqual([])
      expect(outlook.connection()).toBe(state)
    }
    expect(new Set([noSites('FAILED'), noSites('CONNECTED'), noSites('PENDING'), noSites('REFUSED'), noSites(undefined)]).size).toBe(5)
  })

  it('tell a refused access from a server that is away, for each site', async () => {
    const xml = '<?xml version="1.0" encoding="UTF-8"?><outlook:SiteDirectory xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:outlook="https://geckoprojects.org/weather/outlook/1.0" connection="CONNECTED"><sites id="default/a" connection="FAILED"/><sites id="u-1/b" connection="REFUSED" ownConnection="true" lastContact="2027-01-02T13:09:16.000+0000" keptUntil="2027-01-09T13:14:16.000+0000"/><sites id="c" connection="CONNECTED"/><sites id="d"/></outlook:SiteDirectory>'
    const [a, b, c, d] = await new PortalOutlook(server(200, xml).calls).sites()
    expect(b.connection).toEqual({ state: 'REFUSED', own: true, lastContact: new Date('2027-01-02T13:09:16Z'), keptUntil: new Date('2027-01-09T13:14:16Z') })
    expect(connectionProblem(a.connection)).toContain('nicht erreichbar')
    expect(connectionProblem(b.connection)).toContain('lehnt Ihren Zugang ab')
    expect(connectionProblem({ state: 'REFUSED', own: false })).toContain('Betreiber')
    expect([connectionProblem(c.connection), d.connection, connectionProblem(undefined)]).toEqual([undefined, undefined, undefined])
  })

  it('say where the own station stands, and put it elsewhere', async () => {
    const directory = (a: string) => `<?xml version="1.0" encoding="UTF-8"?><outlook:SiteDirectory xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:outlook="https://geckoprojects.org/weather/outlook/1.0"${a}/>`
    const { asked, calls } = server(204, '')
    const outlook = new PortalOutlook(server(200, directory(' stationName="Dach" stationSiteId="default/gera" stationChosen="true"')).calls, calls)
    await outlook.sites()
    expect(outlook.station()).toEqual({ name: 'Dach', siteId: 'default/gera', chosen: true })
    const told = new PortalOutlook(server(200, directory(' stationName="Dach" stationSiteId="default/gera" stationActivity="SILENT" stationLastSeen="2027-01-02T16:41:00.000+0000"')).calls)
    await told.sites()
    expect(told.station()).toMatchObject({ activity: 'SILENT', lastSeen: new Date('2027-01-02T16:41:00Z') })
    await outlook.assignStation!('default/gera')
    expect(asked[0].url).toBe('/api/weather/x/assign?siteId=default%2Fgera')
    await expect(new PortalOutlook(calls, server(403, 'x').calls).assignStation!('a')).rejects.toThrow('nicht zuordnen')
    const without = new PortalOutlook(server(200, directory('')).calls)
    await without.sites()
    expect(without.station()).toBeUndefined()
    expect(without.assignStation).toBeUndefined()
  })

  it('give an access in the body, and read it back without its secret', async () => {
    const xml = '<?xml version="1.0" encoding="UTF-8"?><outlook:Access xmi:version="2.0" xmlns:xmi="http://www.omg.org/XMI" xmlns:outlook="https://geckoprojects.org/weather/outlook/1.0" clientId="access-1" connection="PENDING"/>'
    const { asked, calls } = server(200, xml)
    expect(await new PortalConnection(calls).connect('access-1', 'gehe&im')).toEqual({ clientId: 'access-1', connection: 'PENDING' })
    expect(asked[0].url).toBe('/api/weather/x/connect')
    expect(String(asked[0].init.body)).toContain('secret="gehe&amp;im"')
    expect(await new PortalConnection(server(200, xml.replace(/ clientId.*"PENDING"/, '')).calls).access()).toEqual({ clientId: undefined, connection: undefined })
    await expect(new PortalConnection(server(500, 'IN_USE: each').calls).connect('a', 'b')).rejects.toMatchObject({ reason: 'IN_USE' })
  })
})
