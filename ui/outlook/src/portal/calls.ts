/*
 * Copyright (c) 2026 Data In Motion and others.
 * SPDX-License-Identifier: EPL-2.0
 */
/**
 * Calling a remote service of the weather server or a companion directly: POST under the address the
 * portal's gateway gives it, with the token of the person signed in, XMI in both directions. The page
 * knows where its service is, so it asks no registry.
 */
import { BasicResourceSet, URI, XMIResource, XMIResourceFactory, type EObject } from '@emfts/core'
import { refusalFor } from '../sites.ddsr/model.js'

/** All the page needs of a session: a fresh token, or null without one */
export type TokenSource = () => Promise<string | null>

export class Calls {
  constructor(
    /** The service's path, such as `/api/weather/gecko-weather/ownoutlook` */
    private readonly base: string,
    private readonly token: TokenSource,
    private readonly http: typeof fetch = (...args) => fetch(...args),
  ) {}

  /** The answer's roots; none for an answer without a body */
  async call(operation: string, args: Record<string, string | number> = {}, body?: EObject): Promise<EObject[]> {
    const query = new URLSearchParams(Object.entries(args).map(([k, v]) => [k, String(v)])).toString()
    const headers: Record<string, string> = { Accept: 'application/xml' }
    if (body) headers['Content-Type'] = 'application/xml'
    const token = await this.token()
    if (token) headers.Authorization = `Bearer ${token}`
    const response = await this.http(`${this.base}/${operation}${query && `?${query}`}`, {
      method: 'POST',
      headers,
      body: body && write(body),
      cache: 'no-store',
    })
    const answer = await response.text()
    if (!response.ok) throw refusalFor(response.status, answer) ?? new Error(`${operation}: HTTP ${response.status} ${answer.slice(0, 200)}`)
    // a sign-in page that a gateway puts in the way is no answer
    if (answer.trim() && /^\s*<(!doctype )?html/i.test(answer)) throw new Error(`${operation}: Antwort ist kein Modell`)
    return answer.trim() ? read(answer) : []
  }
}

function read(xml: string): EObject[] {
  const set = new BasicResourceSet()
  set.getResourceFactoryRegistry().getExtensionToFactoryMap().set('xmi', new XMIResourceFactory())
  const resource = set.createResource(URI.createURI('answer.xmi')) as XMIResource
  resource.loadFromString(xml)
  return Array.from(resource.getContents()) as EObject[]
}

function write(object: EObject): string {
  const resource = new XMIResource(URI.createURI('body.xmi'))
  resource.getContents().add(object)
  return resource.saveToString()
}
