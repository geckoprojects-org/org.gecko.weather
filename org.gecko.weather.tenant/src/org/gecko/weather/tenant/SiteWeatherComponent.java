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

import java.util.List;
import java.util.Objects;
import java.util.concurrent.Flow;
import java.util.stream.Stream;

import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.SiteStations;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.sites.ShortForm;
import org.gecko.weather.sites.SiteWeather;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * {@link SiteWeather} over the registry and the weather service, narrowed to the caller's own sites.
 * Exported as a remote service; its contract demands a role, so a node that verifies no tokens does
 * not export it at all.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Component(property = {
		"service.exported.interfaces=org.gecko.weather.sites.SiteWeather",
		"service.exported.configs=fennec.rest",
		"ddsr.provider.name=gecko-weather" })
public class SiteWeatherComponent implements SiteWeather {

	private final OwnSites sites;
	private final WeatherService weather;
	private final Announcements announcements;

	@Activate
	public SiteWeatherComponent(@Reference Caller caller, @Reference SiteRegistry registry, @Reference WeatherService weather,
			@Reference Announcements announcements) {
		this.sites = new OwnSites(caller, registry);
		this.weather = weather;
		this.announcements = announcements;
	}

	@Override
	public List<Site> sites() {
		return sites.list().stream().map(OwnSites::handedOut).toList();
	}

	@Override
	public List<SourceDataset> datasets(String siteId) {
		return shown(sites.get(siteId)).map(ShortForm::header).toList();
	}

	@Override
	public SourceDataset dataset(String siteId, String providerId, String productId, String stationId) {
		return shown(sites.get(siteId))
				.filter(d -> Objects.equals(providerId, d.getProviderId()) && Objects.equals(productId, d.getProductId())
						&& Objects.equals(blankToNull(stationId), d.getStationId()))
				.findFirst().map(ShortForm::shorten).orElse(null);
	}

	@Override
	public Flow.Publisher<String> changes() {
		// now, not with the first value: only this thread carries the caller
		String owner = sites.owner();
		return announcements.of(owner, siteId -> sites.owns(owner, siteId));
	}

	private Stream<SourceDataset> shown(Site site) {
		return weather.report(site.getId()).stream().flatMap(r -> r.getDatasets().stream())
				.filter(d -> d.getOrigin() != Origin.COMPUTED && fromShownStation(site, d));
	}

	/** The server binds more stations than it shows. */
	private static boolean fromShownStation(Site site, SourceDataset dataset) {
		return dataset.getStationId() == null || SiteStations.shown(site, dataset.getProviderId(), dataset.getProductId()).stream()
				.anyMatch(b -> dataset.getStationId().equals(b.getStation().getId()));
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text;
	}

}
