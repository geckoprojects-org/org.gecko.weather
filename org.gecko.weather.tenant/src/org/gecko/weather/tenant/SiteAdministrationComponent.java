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
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.gecko.weather.api.IngestControl;
import org.gecko.weather.api.SiteRegistration;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.SiteStations;
import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.Place;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.places.PlaceDirectory;
import org.gecko.weather.sites.SiteAdministration;
import org.gecko.weather.sites.SiteRefusedException;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;

/**
 * {@link SiteAdministration} over the registry, for the caller's own sites. The station is that of
 * MOSMIX_L, the one forecast by station the server has.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Component(property = {
		"service.exported.interfaces=org.gecko.weather.sites.SiteAdministration",
		"service.exported.configs=fennec.rest",
		"ddsr.provider.name=gecko-weather" })
public class SiteAdministrationComponent implements SiteAdministration {

	static final String PROVIDER = "dwd";
	static final String PRODUCT = "MOSMIX_L";
	static final int MAX_NAME = 100;
	static final int MAX_PROPOSALS = 10;
	static final int MAX_PLACES = 20;

	private static final Logger LOG = Logger.getLogger(SiteAdministrationComponent.class.getName());

	private final OwnSites sites;
	private final SiteRegistry registry;
	private final IngestControl ingest;
	private final PlaceDirectory places;
	private final Announcements announcements;
	/** A run downloads; the caller does not wait for it. */
	private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "weather-new-site");
		t.setDaemon(true);
		return t;
	});
	private final AtomicBoolean waiting = new AtomicBoolean();

	@Activate
	public SiteAdministrationComponent(@Reference Caller caller, @Reference SiteRegistry registry, @Reference IngestControl ingest,
			@Reference PlaceDirectory places, @Reference Announcements announcements) {
		this.sites = new OwnSites(caller, registry);
		this.registry = registry;
		this.ingest = ingest;
		this.places = places;
		this.announcements = announcements;
	}

	@Deactivate
	void deactivate() {
		executor.shutdownNow();
	}

	@Override
	public List<Site> sites() {
		return sites.list().stream().map(OwnSites::handedOut).toList();
	}

	@Override
	public List<Place> findPlaces(Place wanted, int max) {
		sites.owner();
		return places.find(wanted == null ? null : wanted.getName(), Math.clamp(max, 1, MAX_PLACES));
	}

	@Override
	public List<StationBinding> propose(GeoPosition place, int max) {
		sites.owner();
		return near(place("", place), Math.clamp(max, 1, MAX_PROPOSALS));
	}

	/** One at a time, or two at once would both find room for the last site. */
	@Override
	public synchronized Site create(Site wanted, String stationId) {
		String owner = sites.owner();
		SiteRegistration registration = place(name(wanted == null ? null : wanted.getName()), wanted == null ? null : wanted.getPosition())
				.withAttributes(Map.of(Owners.ATTRIBUTE, owner));
		if (sites.list().size() >= MAX_SITES) {
			throw SiteRefusedException.of(SiteRefusedException.LIMIT, "no more than " + MAX_SITES + " sites");
		}
		if (near(registration, 1).isEmpty()) {
			throw SiteRefusedException.of(SiteRefusedException.NOT_COVERED, "no station is near enough");
		}
		Site site = registry.register(registration);
		if (!isBlank(stationId)) {
			try {
				assign(site.getId(), stationId);
			} catch (RuntimeException e) {
				registry.remove(site.getId());
				throw e;
			}
		}
		fetchSoon();
		return changed(sites.get(site.getId()));
	}

	@Override
	public Site rename(String siteId, String name) {
		return changed(registry.rename(sites.get(siteId).getId(), name(name)));
	}

	@Override
	public Site assignStation(String siteId, String stationId) {
		String id = sites.get(siteId).getId();
		if (isBlank(stationId)) {
			registry.unassign(id, PROVIDER, PRODUCT);
		} else {
			assign(id, stationId);
		}
		// what the site rests on does not stand beside itself
		sites.get(id).getBindings().stream().filter(b -> b.getRank() == 0 && b instanceof StationBinding)
				.forEach(b -> registry.drop(id, b.getProviderId(), b.getProductId(), ((StationBinding) b).getStation().getId()));
		fetchSoon();
		return changed(sites.get(id));
	}

	/** One at a time, as with {@link #create}. */
	@Override
	public synchronized Site addStation(String siteId, String stationId) {
		Site site = sites.get(siteId);
		String wanted = stationId == null ? "" : stationId.strip();
		List<StationBinding> shown = SiteStations.shown(site, PROVIDER, PRODUCT);
		if (shown.stream().anyMatch(b -> b.getStation().getId().equals(wanted))) {
			return OwnSites.handedOut(site);
		}
		if (site.getBindings().stream().filter(SiteStations::isAdded).count() >= MAX_ADDED_STATIONS) {
			throw SiteRefusedException.of(SiteRefusedException.STATION_LIMIT, "no more than " + MAX_ADDED_STATIONS + " further stations");
		}
		requireStations();
		try {
			registry.add(site.getId(), PROVIDER, PRODUCT, wanted);
		} catch (IllegalArgumentException e) {
			throw SiteRefusedException.of(SiteRefusedException.STATION, "no such station");
		}
		fetchSoon();
		return changed(sites.get(siteId));
	}

	@Override
	public Site dropStation(String siteId, String stationId) {
		return changed(registry.drop(sites.get(siteId).getId(), PROVIDER, PRODUCT, stationId));
	}

	@Override
	public void remove(String siteId) {
		registry.remove(sites.get(siteId).getId());
		announcements.changed(sites.owner());
	}

	// --- internals -------------------------------------------------------------------------

	private void assign(String siteId, String stationId) {
		requireStations();
		try {
			registry.assign(siteId, PROVIDER, PRODUCT, stationId.strip());
		} catch (IllegalArgumentException e) {
			throw SiteRefusedException.of(SiteRefusedException.STATION, "no such station");
		}
	}

	private List<StationBinding> near(SiteRegistration place, int max) {
		requireStations();
		return registry.propose(place, max).stream()
				.filter(b -> PROVIDER.equals(b.getProviderId()) && PRODUCT.equals(b.getProductId()))
				.filter(StationBinding.class::isInstance).map(StationBinding.class::cast).toList();
	}

	/** The product's job is there once its list of stations is loaded. */
	private void requireStations() {
		if (ingest.status().stream().noneMatch(s -> PROVIDER.equals(s.providerId()) && PRODUCT.equals(s.productId()))) {
			throw SiteRefusedException.of(SiteRefusedException.NOT_READY, "the stations are not loaded yet");
		}
	}

	/** Runs that wait already will see this change too. */
	private void fetchSoon() {
		if (!waiting.compareAndSet(false, true)) {
			return;
		}
		executor.execute(() -> {
			waiting.set(false);
			runNow(PROVIDER, PRODUCT);
			// the others after the forecast; where nothing is missing they ask and download nothing
			ingest.status().stream().filter(s -> !PRODUCT.equals(s.productId()) || !PROVIDER.equals(s.providerId()))
					.forEach(s -> runNow(s.providerId(), s.productId()));
		});
	}

	private void runNow(String provider, String product) {
		try {
			ingest.runNow(provider, product);
		} catch (RuntimeException e) {
			LOG.log(Level.WARNING, "No run of " + product + " for a changed site; the next regular one brings its data", e);
		}
	}

	private static SiteRegistration place(String name, GeoPosition position) {
		// written so that NaN is refused as well
		if (position == null || !(Math.abs(position.getLatitude()) <= 90 && Math.abs(position.getLongitude()) <= 180)) {
			throw SiteRefusedException.of(SiteRefusedException.POSITION, "latitude within 90, longitude within 180 degrees");
		}
		return SiteRegistration.of(name, position.getLatitude(), position.getLongitude());
	}

	private static String name(String name) {
		String stripped = name == null ? "" : name.strip();
		if (stripped.isEmpty() || stripped.length() > MAX_NAME || stripped.chars().anyMatch(Character::isISOControl)) {
			throw SiteRefusedException.of(SiteRefusedException.NAME, "1 to " + MAX_NAME + " characters on one line");
		}
		return stripped;
	}

	private static boolean isBlank(String text) {
		return text == null || text.isBlank();
	}

	/** Whoever reads the owner's sites is told to look again. */
	private Site changed(Site site) {
		announcements.changed(sites.owner());
		return OwnSites.handedOut(site);
	}

}
