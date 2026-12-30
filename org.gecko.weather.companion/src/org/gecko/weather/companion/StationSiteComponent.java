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
package org.gecko.weather.companion;

import java.util.function.Supplier;

import org.eclipse.fennec.services.common.CallPrincipal;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.UnknownSiteException;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * {@link StationSite} for the person the call's token names.
 *
 * @author Mark Hoffmann
 * @since 30.12.2026
 */
@Component(property = {
		"service.exported.interfaces=org.gecko.weather.companion.StationSite",
		"service.exported.configs=fennec.rest",
		"service.exported.intents=fennec.bearer",
		"ddsr.provider.name=gecko-weather" })
public class StationSiteComponent implements StationSite {

	private final SiteRegistry registry;
	private final StationChoices choices;
	private final Supplier<String> caller;

	@Activate
	public StationSiteComponent(@Reference SiteRegistry registry, @Reference StationChoices choices) {
		this(registry, choices, CallPrincipal::subject);
	}

	StationSiteComponent(SiteRegistry registry, StationChoices choices, Supplier<String> caller) {
		this.registry = registry;
		this.choices = choices;
		this.caller = caller;
	}

	@Override
	public void assign(String siteId) {
		String owner = caller.get();
		boolean known = siteId == null || siteId.isBlank() || OwnStation.SITE.equals(siteId) || View.of(registry, owner).get(siteId).isPresent();
		if (!known) {
			throw new UnknownSiteException(siteId);
		}
		choices.put(owner, siteId);
	}

}
