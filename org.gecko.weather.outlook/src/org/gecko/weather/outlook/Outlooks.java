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
package org.gecko.weather.outlook;

import static java.util.Objects.requireNonNull;

import java.time.Clock;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.outlook.internal.OutlookBuilder;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.gecko.weather.outlook.model.outlook.SiteEntry;

/**
 * Turns sites and their reports into what a weather page shows. It knows no registry: which sites a
 * caller gets to see is decided by the service in front of it.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
public final class Outlooks {

	private final OutlookBuilder builder;
	private final ZoneId defaultZone;
	private final Clock clock;

	/**
	 * @param hours       hours from the current full hour on
	 * @param days        days from tomorrow on
	 * @param pastHours   hours before the current full hour an outlook starts with
	 * @param defaultZone for a site that names none
	 */
	public Outlooks(int hours, int days, int pastHours, ZoneId defaultZone, Clock clock) {
		this.builder = new OutlookBuilder(hours, days, pastHours);
		this.defaultZone = requireNonNull(defaultZone, "defaultZone");
		this.clock = requireNonNull(clock, "clock");
	}

	/** The active ones of these sites, by id. */
	public SiteDirectory directory(List<Site> sites) {
		OutlookFactory factory = OutlookFactory.eINSTANCE;
		SiteDirectory directory = factory.createSiteDirectory();
		sites.stream().filter(Site::isActive).sorted(Comparator.comparing(Site::getId)).forEach(site -> {
			SiteEntry e = factory.createSiteEntry();
			e.setId(site.getId());
			e.setName(site.getName());
			if (site.getPosition() != null) {
				e.setLatitude(site.getPosition().getLatitude());
				e.setLongitude(site.getPosition().getLongitude());
			}
			e.setTimeZone(zone(site).getId());
			directory.getSites().add(e);
		});
		return directory;
	}

	/** The site's outlook as of now, without hours and days while there is no report. */
	public Outlook outlook(Site site, Optional<WeatherReport> report) {
		return builder.build(site, report, zone(site), clock.instant());
	}

	private ZoneId zone(Site site) {
		try {
			return site.getTimeZone() == null || site.getTimeZone().isBlank() ? defaultZone : ZoneId.of(site.getTimeZone());
		} catch (DateTimeException e) {
			return defaultZone;
		}
	}

}
