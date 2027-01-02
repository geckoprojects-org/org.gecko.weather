/**
 * Copyright (c) 2012 - 2026 Data In Motion and others.
 * All rights reserved.
 *
 * This program and the accompanying materials are made
 * available under the terms of the Eclipse Public License 2.0
 * which is available at https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Data In Motion - initial API and implementation
 */
package org.gecko.weather.tenant;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.SiteStations;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.model.weather.Site;

/**
 * The registry as the current caller may see it. Every service offered outside goes through here and
 * asks for a site in no other way.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
class OwnSites {

	private final Caller caller;
	private final SiteRegistry registry;

	OwnSites(Caller caller, SiteRegistry registry) {
		this.caller = caller;
		this.registry = registry;
	}

	String owner() {
		return caller.owner();
	}

	/** The caller's active sites, by id. */
	List<Site> list() {
		String owner = caller.owner();
		return registry.list().stream().filter(s -> s.isActive() && Owners.owns(owner, s))
				.sorted(Comparator.comparing(Site::getId)).toList();
	}

	/** The caller's site. Somebody else's, an inactive one and none at all are the same. */
	Site get(String siteId) {
		String owner = caller.owner();
		return (siteId == null ? Stream.<Site>empty() : registry.get(siteId).stream())
				.filter(s -> s.isActive() && Owners.owns(owner, s)).findFirst()
				.orElseThrow(() -> new UnknownSiteException(siteId));
	}

	/** As {@link #get} sees it, for an owner whose call is over. */
	boolean owns(String owner, String siteId) {
		return registry.get(siteId).filter(s -> s.isActive() && Owners.owns(owner, s)).isPresent();
	}

	/** A copy without the owner and without the stations that are bound only in case. */
	static Site handedOut(Site site) {
		Site copy = EcoreUtil.copy(site);
		copy.getAttributes().removeKey(Owners.ATTRIBUTE);
		copy.getBindings().removeIf(b -> b.getRank() != 0 && !SiteStations.isAdded(b));
		return copy;
	}

}
