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
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.fennec.services.common.CallPrincipal;
import org.gecko.weather.api.Reports;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.SiteStations;
import org.gecko.weather.api.StationReceiver;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherConnection.State;
import org.gecko.weather.api.WeatherConstants;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.outlook.Outlooks;
import org.gecko.weather.outlook.WeatherOutlook;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.gecko.weather.outlook.model.outlook.SiteEntry;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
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
 * The companion's own station is seen by everybody. Its measurements stand beside the forecast of the site
 * the caller has chosen for them, else of the nearest around it; where there is none, the station is a place
 * of its own with the forecast of the nearest site.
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
	/** So near the station's measurements are those of the site. */
	static final double MEASURED_HERE_METERS = 1_000;
	/** So near a site's forecast says something about the station's place. */
	static final double FORECAST_HERE_METERS = 20_000;

	/** Silent for longer, the station does not count as active; its line turns pale after the same time. */
	private static final Duration ACTIVE = Duration.ofMinutes(10);
	/** An ended access is said at once if the answer is quick; else with the next look, a minute later. */
	private static final Duration PATIENCE = Duration.ofSeconds(1);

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

	private final SiteRegistry registry;
	private final WeatherService weather;
	private final Connections connections;
	private final OwnStation station;
	private final StationChoices choices;
	private final Outlooks outlooks;
	private final Supplier<String> caller;
	private final Clock clock;
	/** Not there, the page still is. */
	@Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC)
	volatile StationReceiver receiver;

	/** @param model holds the export until the outlook model is registered with Fennec EMF */
	@Activate
	public CompanionOutlookComponent(@Reference SiteRegistry registry, @Reference WeatherService weather, @Reference Connections connections,
			@Reference OwnStation station, @Reference StationChoices choices, @Reference OutlookFactory model, Config config) {
		this(registry, weather, connections, station, choices, CallPrincipal::subject, new Outlooks(config.hours(), config.days(), config.pastHours(),
				ZoneId.of(config.defaultTimeZone()), Clock.systemUTC()), Clock.systemUTC());
	}

	CompanionOutlookComponent(SiteRegistry registry, WeatherService weather, Connections connections, OwnStation station,
			StationChoices choices, Supplier<String> caller, Outlooks outlooks, Clock clock) {
		this.registry = registry;
		this.weather = weather;
		this.connections = connections;
		this.station = station;
		this.choices = choices;
		this.caller = caller;
		this.outlooks = outlooks;
		this.clock = clock;
	}

	@Override
	public SiteDirectory sites() {
		View view = View.of(registry, caller.get());
		List<String> mine = Stream.concat(Stream.of(Connections.SHARED), ownConnection().stream()).toList();
		// both on their way before waiting for either
		mine.forEach(c -> connections.check(c, Duration.ZERO));
		mine.forEach(c -> connections.check(c, PATIENCE));
		Optional<Place> place = place(view);
		Stream<Site> alone = place.filter(p -> p.site().isEmpty()).map(Place::station).stream();
		SiteDirectory directory = outlooks.directory(Stream.concat(view.shown(), alone).toList());
		directory.setConnection(connections.state(explaining(view)).name());
		directory.getSites().forEach(entry -> view.get(entry.getId())
				.or(() -> place.flatMap(p -> view.nearest(p.station(), FORECAST_HERE_METERS))).ifPresent(site -> sayConnection(view, site, entry)));
		place.ifPresent(p -> {
			directory.setStationName(p.station().getName());
			directory.setStationSiteId(p.site().map(Site::getId).orElse(OwnStation.SITE));
			directory.setStationChosen(p.chosen());
			Optional<Instant> seen = lastSeen();
			directory.setStationActivity(activity(seen).name());
			seen.map(Date::from).ifPresent(directory::setStationLastSeen);
		});
		return directory;
	}

	/** In the order they are looked at: each makes the later ones meaningless. */
	private enum Activity {
		UNREACHABLE, OFFLINE, ACTIVE, TESTING, SILENT
	}

	private Activity activity(Optional<Instant> seen) {
		StationReceiver r = receiver;
		Instant since = clock.instant().minus(ACTIVE);
		if (r == null || !r.isConnected()) {
			return Activity.UNREACHABLE;
		}
		if (!r.isOnline()) {
			return Activity.OFFLINE;
		}
		if (seen.filter(t -> !t.isBefore(since)).isPresent()) {
			return Activity.ACTIVE;
		}
		return r.lastTest().filter(t -> !t.isBefore(since)).isPresent() ? Activity.TESTING : Activity.SILENT;
	}

	private Optional<Instant> lastSeen() {
		return weather.report(OwnStation.SITE).stream().flatMap(r -> r.getDatasets().stream()).filter(d -> d.getOrigin() == Origin.LOCAL_STATION)
				.map(SourceDataset::getIssuedAt).filter(Objects::nonNull).max(Comparator.naturalOrder());
	}

	@Override
	public Outlook outlook(String siteId) {
		View view = View.of(registry, caller.get());
		Optional<Place> place = place(view);
		if (place.isPresent() && OwnStation.SITE.equals(siteId)) {
			Site station = place.get().station();
			Optional<Site> near = view.nearest(station, FORECAST_HERE_METERS);
			return outlooks.outlook(near.map(s -> withStationsOf(station, view, s)).orElse(station), withStation(near.flatMap(s -> forecast(view, s)), 0));
		}
		Site site = view.get(siteId).orElseThrow(() -> new UnknownSiteException(siteId));
		Optional<WeatherReport> forecast = forecast(view, site);
		boolean measured = place.flatMap(Place::site).filter(at -> at == site || view.twin(site).filter(t -> t == at).isPresent()).isPresent();
		return outlooks.outlook(withStationsOf(site, view, site), measured ? withStation(forecast, View.distance(place.get().station(), site)) : forecast);
	}

	/**
	 * Where the station's measurements are shown to the caller: at the site they have chosen, else at the
	 * nearest around it, else, with no site, on their own.
	 */
	private Optional<Place> place(View view) {
		Optional<Site> station = this.station.site();
		if (station.isEmpty()) {
			return Optional.empty();
		}
		Optional<String> choice = choices.get(caller.get());
		if (choice.filter(OwnStation.SITE::equals).isPresent()) {
			return Optional.of(new Place(station.get(), Optional.empty(), true));
		}
		// the place chosen may be shown under the name it has in the other connection by now
		Optional<Site> chosen = choice.flatMap(view::get).map(s -> view.shown().anyMatch(o -> o == s) ? s : view.twin(s).orElse(s));
		return Optional.of(new Place(station.get(), chosen.or(() -> view.nearest(station.get(), MEASURED_HERE_METERS)), chosen.isPresent()));
	}

	private record Place(Site station, Optional<Site> site, boolean chosen) {
	}

	/** Of a place in both connections the newer forecast of each source, so also of a station added in only one. */
	private Optional<WeatherReport> forecast(View view, Site site) {
		List<WeatherReport> reports = Stream.concat(Stream.of(site), view.twin(site).stream()).flatMap(s -> weather.report(s.getId()).stream())
				.sorted(Comparator.comparing(CompanionOutlookComponent::issued).reversed()).toList();
		if (reports.size() < 2) {
			return reports.stream().findFirst();
		}
		WeatherReport both = EcoreUtil.copy(reports.getFirst());
		for (SourceDataset other : reports.getLast().getDatasets()) {
			Optional<SourceDataset> same = both.getDatasets().stream().filter(d -> Reports.sameSource(d, other)).findFirst();
			if (same.isEmpty() || isNewer(other, same.get())) {
				same.ifPresent(both.getDatasets()::remove);
				both.getDatasets().add(EcoreUtil.copy(other));
			}
		}
		return Optional.of(both);
	}

	/** This place with the stations of a site, those added in its other connection too; in a copy. */
	private static Site withStationsOf(Site place, View view, Site site) {
		Site copy = EcoreUtil.copy(place);
		copy.getBindings().clear();
		copy.getBindings().addAll(EcoreUtil.copyAll(site.getBindings()));
		view.twin(site).ifPresent(t -> t.getBindings().stream().filter(SiteStations::isAdded).forEach(b -> copy.getBindings().add(EcoreUtil.copy(b))));
		return copy;
	}

	/**
	 * The forecast with the station's measurements beside it, in a copy; without a forecast the station's report.
	 *
	 * @param meters from the station to the place shown
	 */
	private Optional<WeatherReport> withStation(Optional<WeatherReport> forecast, double meters) {
		Optional<WeatherReport> measured = weather.report(OwnStation.SITE);
		if (measured.isEmpty()) {
			return forecast;
		}
		WeatherReport both = EcoreUtil.copy(forecast.orElseGet(measured::get));
		if (forecast.isPresent()) {
			measured.get().getDatasets().stream().filter(d -> d.getOrigin() == Origin.LOCAL_STATION)
					.forEach(d -> both.getDatasets().add(EcoreUtil.copy(d)));
		}
		if (Double.isFinite(meters)) {
			both.getDatasets().stream().filter(d -> d.getOrigin() == Origin.LOCAL_STATION).forEach(d -> d.setDistanceMeters(meters));
		}
		return Optional.of(both);
	}

	/** How it is with what brings this site's forecast: of a place in both connections, the better of the two. */
	private void sayConnection(View view, Site site, SiteEntry entry) {
		String connection = Stream.concat(Stream.of(site), view.twin(site).stream()).map(s -> s.getId().substring(0, s.getId().indexOf('/')))
				.min(Comparator.comparing(c -> connections.state(c) != State.CONNECTED)).orElseThrow();
		entry.setConnection(connections.state(connection).name());
		entry.setOwnConnection(!Connections.SHARED.equals(connection));
		connections.lastContact(connection).map(Date::from).ifPresent(entry::setLastContact);
		connections.keptUntil(connection).map(Date::from).ifPresent(entry::setKeptUntil);
	}

	private Optional<String> ownConnection() {
		String owner = caller.get();
		return owner == null || owner.isBlank() || connections.clientId(owner).isEmpty() ? Optional.empty() : Optional.of(Connections.nameOf(owner));
	}

	/** The connection whose state says something about the page: how the own one does is said where it is kept. */
	private String explaining(View view) {
		return ownConnection().filter(own -> view.shared().isEmpty()).orElse(Connections.SHARED);
	}

	private static boolean isNewer(SourceDataset a, SourceDataset b) {
		return a.getIssuedAt() != null && b.getIssuedAt() != null && a.getIssuedAt().isAfter(b.getIssuedAt());
	}

	private static Instant issued(WeatherReport report) {
		return report.getDatasets().stream().filter(d -> !WeatherConstants.COMPUTED_PROVIDER_ID.equals(d.getProviderId()))
				.map(SourceDataset::getIssuedAt).filter(i -> i != null).max(Comparator.naturalOrder()).orElse(Instant.MIN);
	}

}
