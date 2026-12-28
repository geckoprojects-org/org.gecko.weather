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
import java.util.Objects;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.StationBinding;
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

	private final Caller caller;
	private final SiteRegistry registry;
	private final WeatherService weather;

	@Activate
	public SiteWeatherComponent(@Reference Caller caller, @Reference SiteRegistry registry, @Reference WeatherService weather) {
		this.caller = caller;
		this.registry = registry;
		this.weather = weather;
	}

	@Override
	public List<Site> sites() {
		String owner = caller.owner();
		return registry.list().stream().filter(s -> s.isActive() && Owners.owns(owner, s))
				.sorted(Comparator.comparing(Site::getId)).map(SiteWeatherComponent::handedOut).toList();
	}

	@Override
	public List<SourceDataset> datasets(String siteId) {
		return shown(own(siteId)).map(ShortForm::header).toList();
	}

	@Override
	public SourceDataset dataset(String siteId, String providerId, String productId, String stationId) {
		return shown(own(siteId))
				.filter(d -> Objects.equals(providerId, d.getProviderId()) && Objects.equals(productId, d.getProductId())
						&& Objects.equals(blankToNull(stationId), d.getStationId()))
				.findFirst().map(ShortForm::shorten).orElse(null);
	}

	/** The caller's site. Somebody else's, an inactive one and none at all are the same. */
	private Site own(String siteId) {
		String owner = caller.owner();
		return (siteId == null ? Stream.<Site>empty() : registry.get(siteId).stream())
				.filter(s -> s.isActive() && Owners.owns(owner, s)).findFirst()
				.orElseThrow(() -> new UnknownSiteException(siteId));
	}

	private Stream<SourceDataset> shown(Site site) {
		return weather.report(site.getId()).stream().flatMap(r -> r.getDatasets().stream())
				.filter(d -> d.getOrigin() != Origin.COMPUTED && fromChosenStation(site, d));
	}

	/** The server binds several stations a product; only the first is the site's. */
	private static boolean fromChosenStation(Site site, SourceDataset dataset) {
		return dataset.getStationId() == null || site.getBindings().stream()
				.anyMatch(b -> b.getRank() == 0 && b instanceof StationBinding s && s.getStation() != null
						&& Objects.equals(b.getProviderId(), dataset.getProviderId())
						&& Objects.equals(b.getProductId(), dataset.getProductId())
						&& dataset.getStationId().equals(s.getStation().getId()));
	}

	private static Site handedOut(Site site) {
		Site copy = EcoreUtil.copy(site);
		copy.getAttributes().removeKey(Owners.ATTRIBUTE);
		copy.getBindings().removeIf(b -> b.getRank() != 0);
		return copy;
	}

	private static String blankToNull(String text) {
		return text == null || text.isBlank() ? null : text;
	}

}
