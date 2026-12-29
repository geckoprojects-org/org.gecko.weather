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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.fennec.services.common.CallPrincipal;
import org.gecko.weather.api.Geo;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherConstants;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.outlook.Outlooks;
import org.gecko.weather.outlook.WeatherOutlook;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * {@link WeatherOutlook} at a companion: the sites of the shared connection for everybody, and those of
 * the caller's own connection for the caller. Nothing else in the registry is shown to anybody.
 * <p>
 * The same place in both is shown once: under the name it has in the caller's own connection, with the
 * forecast that was issued last.
 * <p>
 * The companion's own station is seen by everybody. Its measurements stand beside the forecast of the sites
 * around it; where there is none, the station is a place of its own with the forecast of the nearest site.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
@Designate(ocd = CompanionOutlookComponent.Config.class)
@Component(name = CompanionOutlookComponent.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
		"service.exported.interfaces=org.gecko.weather.outlook.WeatherOutlook",
		"service.exported.configs=fennec.rest",
		"ddsr.provider.name=gecko-weather" })
public class CompanionOutlookComponent implements WeatherOutlook {

	static final String PID = "org.gecko.weather.companion.outlook";
	/** Two sites with the same station closer than this are one place. */
	static final double SAME_PLACE_METERS = 100;
	/** So near the station's measurements are those of the site. */
	static final double MEASURED_HERE_METERS = 1_000;
	/** So near a site's forecast says something about the station's place. */
	static final double FORECAST_HERE_METERS = 20_000;

	@ObjectClassDefinition(name = "Gecko Weather companion outlook", description = "What a person sees on a companion")
	public @interface Config {
		@AttributeDefinition(description = "Hours from the current full hour on.")
		int hours() default 24;

		@AttributeDefinition(description = "Days from tomorrow on.")
		int days() default 7;

		@AttributeDefinition(description = "Hours before the current one, where a station of its own has measured.")
		int pastHours() default 6;

		@AttributeDefinition(description = "Time zone for a site that names none.")
		String defaultTimeZone() default "Europe/Berlin";
	}

	/** What a caller sees; {@code own} is empty for a caller without a name. */
	private record View(List<Site> shared, List<Site> own) {

		Stream<Site> all() {
			return Stream.concat(own.stream(), shared.stream());
		}

		/** The same place in the other connection. */
		Optional<Site> twin(Site site) {
			return (own.contains(site) ? shared : own).stream().filter(other -> samePlace(site, other)).findFirst();
		}

	}

	private final SiteRegistry registry;
	private final WeatherService weather;
	private final Connections connections;
	private final OwnStation station;
	private final Outlooks outlooks;
	private final Supplier<String> caller;

	/** @param model holds the export until the outlook model is registered with Fennec EMF */
	@Activate
	public CompanionOutlookComponent(@Reference SiteRegistry registry, @Reference WeatherService weather, @Reference Connections connections,
			@Reference OwnStation station, @Reference OutlookFactory model, Config config) {
		this(registry, weather, connections, station, CallPrincipal::subject, new Outlooks(config.hours(), config.days(), config.pastHours(),
				ZoneId.of(config.defaultTimeZone()), Clock.systemUTC()));
	}

	CompanionOutlookComponent(SiteRegistry registry, WeatherService weather, Connections connections, OwnStation station,
			Supplier<String> caller, Outlooks outlooks) {
		this.registry = registry;
		this.weather = weather;
		this.connections = connections;
		this.station = station;
		this.caller = caller;
		this.outlooks = outlooks;
	}

	@Override
	public SiteDirectory sites() {
		View view = view();
		Stream<Site> fetched = Stream.concat(view.own().stream(), view.shared().stream().filter(s -> view.twin(s).isEmpty()));
		Stream<Site> alone = station.site().stream().filter(s -> nearest(view, s, MEASURED_HERE_METERS).isEmpty());
		List<Site> shown = Stream.concat(fetched, alone).toList();
		SiteDirectory directory = outlooks.directory(shown);
		directory.setConnection(connections.state(explaining(view)).name());
		return directory;
	}

	@Override
	public Outlook outlook(String siteId) {
		View view = view();
		Optional<Site> measured = station.site();
		if (measured.isPresent() && OwnStation.SITE.equals(siteId)) {
			Site site = measured.get();
			return outlooks.outlook(site, withStation(nearest(view, site, FORECAST_HERE_METERS).flatMap(s -> forecast(view, s))));
		}
		Site site = view.all().filter(s -> s.getId().equals(siteId)).findFirst().orElseThrow(() -> new UnknownSiteException(siteId));
		Optional<WeatherReport> forecast = forecast(view, site);
		return outlooks.outlook(site, measured.filter(m -> distance(m, site) <= MEASURED_HERE_METERS).isPresent() ? withStation(forecast) : forecast);
	}

	private Optional<WeatherReport> forecast(View view, Site site) {
		Optional<WeatherReport> report = weather.report(site.getId());
		Optional<WeatherReport> other = view.twin(site).flatMap(t -> weather.report(t.getId()));
		return Stream.of(report, other).flatMap(Optional::stream).max(Comparator.comparing(CompanionOutlookComponent::issued));
	}

	/** The forecast with the station's measurements beside it, in a copy; without a forecast the station's report. */
	private Optional<WeatherReport> withStation(Optional<WeatherReport> forecast) {
		Optional<WeatherReport> measured = weather.report(OwnStation.SITE);
		if (forecast.isEmpty() || measured.isEmpty()) {
			return forecast.or(() -> measured);
		}
		WeatherReport both = EcoreUtil.copy(forecast.get());
		measured.get().getDatasets().stream().filter(d -> d.getOrigin() == Origin.LOCAL_STATION)
				.forEach(d -> both.getDatasets().add(EcoreUtil.copy(d)));
		return Optional.of(both);
	}

	private static Optional<Site> nearest(View view, Site place, double meters) {
		return view.all().filter(s -> distance(place, s) <= meters).min(Comparator.comparingDouble(s -> distance(place, s)));
	}

	private static double distance(Site a, Site b) {
		return a.getPosition() == null || b.getPosition() == null ? Double.POSITIVE_INFINITY : Geo.distanceMeters(a.getPosition(), b.getPosition());
	}

	private View view() {
		String owner = caller.get();
		List<Site> active = registry.list().stream().filter(Site::isActive).toList();
		return new View(of(Connections.SHARED, active), owner == null || owner.isBlank() ? List.of() : of(Connections.nameOf(owner), active));
	}

	private static List<Site> of(String connection, List<Site> sites) {
		return sites.stream().filter(s -> s.getId().startsWith(connection + "/")).sorted(Comparator.comparing(Site::getId)).toList();
	}

	/** The connection whose state says something about the page: how the own one does is said where it is kept. */
	private String explaining(View view) {
		String owner = caller.get();
		boolean ownOnly = view.shared().isEmpty() && owner != null && !owner.isBlank() && connections.clientId(owner).isPresent();
		return ownOnly ? Connections.nameOf(owner) : Connections.SHARED;
	}

	private static boolean samePlace(Site a, Site b) {
		return station(a).isPresent() && station(a).equals(station(b)) && distance(a, b) <= SAME_PLACE_METERS;
	}

	private static Optional<String> station(Site site) {
		return site.getBindings().stream().filter(b -> b.getRank() == 0).filter(StationBinding.class::isInstance)
				.map(StationBinding.class::cast).filter(b -> b.getStation() != null).map(b -> b.getStation().getId()).findFirst();
	}

	private static Instant issued(WeatherReport report) {
		return report.getDatasets().stream().filter(d -> !WeatherConstants.COMPUTED_PROVIDER_ID.equals(d.getProviderId()))
				.map(SourceDataset::getIssuedAt).filter(i -> i != null).max(Comparator.naturalOrder()).orElse(Instant.MIN);
	}

}
