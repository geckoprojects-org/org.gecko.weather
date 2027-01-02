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

import java.time.Clock;
import java.time.ZoneId;

import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.outlook.Outlooks;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * {@link OwnOutlook} over the weather service. The server has no station of its own, so an outlook
 * looks back no further than it takes to see where now is.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Component(property = {
		"service.exported.interfaces=org.gecko.weather.tenant.OwnOutlook",
		"service.exported.configs=fennec.rest",
		"ddsr.provider.name=gecko-weather" })
public class OwnOutlookComponent implements OwnOutlook {

	private static final int HOURS = 24;
	private static final int DAYS = 7;
	private static final int PAST_HOURS = 2;

	private final OwnSites sites;
	private final WeatherService weather;
	private final Outlooks outlooks = new Outlooks(HOURS, DAYS, PAST_HOURS, ZoneId.of("Europe/Berlin"), Clock.systemUTC());

	/** @param model holds the export until the outlook model is registered with Fennec EMF */
	@Activate
	public OwnOutlookComponent(@Reference Caller caller, @Reference SiteRegistry registry, @Reference WeatherService weather,
			@Reference OutlookFactory model) {
		this.sites = new OwnSites(caller, registry);
		this.weather = weather;
	}

	@Override
	public SiteDirectory sites() {
		return outlooks.directory(sites.list());
	}

	@Override
	public Outlook outlook(String siteId) {
		Site site = sites.get(siteId);
		return outlooks.outlook(site, weather.report(site.getId()));
	}

}
