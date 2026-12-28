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

import java.lang.System.Logger;
import java.lang.System.Logger.Level;

import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.sites.OwnerData;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * {@link OwnerData} over the site registry. The only service here that takes an owner as an argument;
 * its role is what makes that safe.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Component(property = {
		"service.exported.interfaces=org.gecko.weather.sites.OwnerData",
		"service.exported.configs=fennec.rest",
		"ddsr.provider.name=gecko-weather" })
public class OwnerDataComponent implements OwnerData {

	private static final Logger LOG = System.getLogger(OwnerDataComponent.class.getName());

	private final SiteRegistry registry;

	@Activate
	public OwnerDataComponent(@Reference SiteRegistry registry) {
		this.registry = registry;
	}

	@Override
	public void forget(String ownerId) {
		if (ownerId == null || ownerId.isBlank()) {
			throw new IllegalArgumentException("ownerId is required");
		}
		int removed = 0;
		for (Site site : registry.list()) {
			if (Owners.owns(ownerId, site) && remove(site.getId())) {
				removed++;
			}
		}
		LOG.log(Level.INFO, "forgot an owner, {0} site(s) removed", removed);
	}

	private boolean remove(String siteId) {
		try {
			registry.remove(siteId);
			return true;
		} catch (UnknownSiteException e) {
			return false; // gone in the meantime, which is what was asked for
		}
	}

}
