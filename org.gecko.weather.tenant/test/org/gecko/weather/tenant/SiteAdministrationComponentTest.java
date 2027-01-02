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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Flow;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.IntStream;

import org.gecko.weather.api.Geo;
import org.gecko.weather.api.IngestControl;
import org.gecko.weather.api.IngestControl.IngestStatus;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.spi.SiteBindingResolver;
import org.gecko.weather.core.CoreSettings;
import org.gecko.weather.core.SiteRegistryImpl;
import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.Place;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceBinding;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.repository.file.XmiFolderRepository;
import org.gecko.weather.places.PlaceDirectory;
import org.gecko.weather.sites.SiteAdministration;
import org.gecko.weather.sites.SiteRefusedException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.InOrder;

class SiteAdministrationComponentTest {

	private static final WeatherFactory F = WeatherFactory.eINSTANCE;

	@TempDir
	Path tmp;

	private final IngestControl ingest = mock(IngestControl.class);
	private final PlaceDirectory places = mock(PlaceDirectory.class);
	private volatile String owner = "anna";
	private SiteRegistryImpl registry;
	private SiteAdministrationComponent service;

	private final Announcements announcements = new Announcements();

	@BeforeEach
	void setUp() {
		registry = new SiteRegistryImpl(new XmiFolderRepository(tmp), () -> List.of(new Stations()), CoreSettings.DEFAULTS, Clock.systemUTC());
		service = new SiteAdministrationComponent(() -> owner, registry, ingest, places, announcements);
		when(ingest.status()).thenReturn(List.of(idle("MOSMIX_L")));
	}

	@AfterEach
	void tearDown() {
		service.deactivate();
	}

	@Test
	void proposalsAreTheNearestStationsAndRegisterNothing() {
		assertThat(service.propose(place(51.05, 13.74), 5)).extracting(b -> b.getStation().getId()).containsExactly("near", "next");
		assertThat(service.propose(place(51.05, 13.74), 0)).hasSize(1);
		assertThat(service.propose(place(-40, 0), 5)).isEmpty();
		assertThat(registry.list()).isEmpty();
	}

	@Test
	void aNewSiteBelongsToTheCallerAndIsFetchedAtOnce() {
		Site home = service.create(wanted("  Home ", 51.05, 13.74), "");

		assertThat(home.getName()).isEqualTo("Home");
		assertThat(station(home)).isEqualTo("near");
		assertThat(home.getAttributes().containsKey(Owners.ATTRIBUTE)).as("the owner is not handed out").isFalse();
		assertThat(registry.get(home.getId()).orElseThrow().getAttributes().get(Owners.ATTRIBUTE)).isEqualTo("anna");
		verify(ingest, timeout(2000)).runNow("dwd", "MOSMIX_L");
		assertThat(service.sites()).extracting(Site::getId).containsExactly(home.getId());
		owner = "bert";
		assertThat(service.sites()).isEmpty();
	}

	@Test
	void theOtherProductsFollowTheForecast() {
		when(ingest.status()).thenReturn(List.of(idle("UVI"), idle("MOSMIX_L")));
		when(ingest.runNow("dwd", "MOSMIX_L")).thenThrow(new IllegalArgumentException("just gone"));

		service.create(wanted("Home", 51.05, 13.74), "");

		InOrder inOrder = inOrder(ingest);
		inOrder.verify(ingest, timeout(2000)).runNow("dwd", "MOSMIX_L");
		inOrder.verify(ingest, timeout(2000)).runNow("dwd", "UVI");
	}

	private static IngestStatus idle(String product) {
		return new IngestStatus("dwd", product, Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), 0, Optional.empty(), false);
	}

	@Test
	void nothingButNameAndPositionIsTakenFromTheCaller() {
		String others = service.create(wanted("Home", 51.05, 13.74), "").getId();
		owner = "bert";
		Site wanted = wanted("Mine", 51.05, 13.74);
		wanted.setId(others);
		wanted.setActive(false);
		wanted.getAttributes().put(Owners.ATTRIBUTE, "anna");

		Site created = service.create(wanted, "");

		assertThat(created.getId()).isNotEqualTo(others);
		assertThat(service.sites()).extracting(Site::getName).containsExactly("Mine");
		owner = "anna";
		assertThat(service.sites()).extracting(Site::getName).containsExactly("Home");
	}

	@Test
	void theStationIsFixedAndGivenBackToTheNearest() {
		Site home = service.create(wanted("Home", 51.05, 13.74), "next");
		assertThat(station(home)).isEqualTo("next");
		assertThat(station(service.assignStation(home.getId(), null))).isEqualTo("near");
		assertThat(station(service.assignStation(home.getId(), "far"))).as("chosen by hand, however far").isEqualTo("far");
		refused("STATION", () -> service.assignStation(home.getId(), "none"));
		assertThat(station(service.sites().getFirst())).isEqualTo("far");
	}

	@Test
	void furtherStationsStandBesideTheFirstTwoAtTheMost() {
		String id = service.create(wanted("Home", 51.05, 13.74), "").getId();
		assertThat(stations(service.addStation(id, " next "))).containsExactly("near", "next");
		assertThat(stations(service.addStation(id, "next"))).as("it is there").containsExactly("near", "next");
		assertThat(stations(service.addStation(id, "near"))).as("the site's own").containsExactly("near", "next");
		assertThat(stations(service.addStation(id, "far"))).containsExactly("near", "next", "far");
		refused("STATION_LIMIT", () -> service.addStation(id, "other"));
		assertThat(stations(service.dropStation(id, "far"))).containsExactly("near", "next");
		refused("STATION", () -> service.addStation(id, "none"));
		refused("STATION", () -> service.addStation(id, null));
		assertThat(stations(service.sites().getFirst())).containsExactly("near", "next");
	}

	@Test
	void whatTheSiteRestsOnDoesNotStandBesideItself() {
		String id = service.create(wanted("Home", 51.05, 13.74), "").getId();
		service.addStation(id, "next");
		service.addStation(id, "far");
		assertThat(stations(service.assignStation(id, "far"))).containsExactly("far", "next");
		assertThat(stations(service.assignStation(id, ""))).containsExactly("near", "next");
		assertThat(stations(service.addStation(id, "other"))).as("there is room again").containsExactly("near", "next", "other");
	}

	@Test
	void placesAreAskedForByTheNameInTheBody() {
		Place wanted = F.createPlace();
		wanted.setName("Gera");
		when(places.find("Gera", 20)).thenReturn(List.of(wanted));
		assertThat(service.findPlaces(wanted, 1000)).containsExactly(wanted);
		assertThat(service.findPlaces(null, 3)).isEmpty();
	}

	@Test
	void whatCannotBeIsRefusedAndLeavesNothing() {
		refused("NAME", () -> service.create(wanted(" ", 51.05, 13.74), ""));
		refused("NAME", () -> service.create(wanted(null, 51.05, 13.74), ""));
		refused("NAME", () -> service.create(wanted("x".repeat(101), 51.05, 13.74), ""));
		refused("NAME", () -> service.create(wanted("a\nb", 51.05, 13.74), ""));
		refused("POSITION", () -> service.create(wanted("Home", 91, 13.74), ""));
		refused("POSITION", () -> service.create(wanted("Home", Double.NaN, 13.74), ""));
		refused("POSITION", () -> service.propose(place(0, Double.POSITIVE_INFINITY), 3));
		refused("POSITION", () -> service.propose(null, 3));
		Site nowhere = F.createSite();
		nowhere.setName("Home");
		refused("POSITION", () -> service.create(nowhere, ""));
		refused("NAME", () -> service.create(null, ""));
		refused("STATION", () -> service.create(wanted("Home", 51.05, 13.74), "none"));
		refused("NOT_COVERED", () -> service.create(wanted("Sea", -40, 0), ""));
		when(ingest.status()).thenReturn(List.of());
		refused("NOT_READY", () -> service.create(wanted("Home", 51.05, 13.74), ""));

		assertThat(registry.list()).isEmpty();
		verify(ingest, never()).runNow("dwd", "MOSMIX_L");
	}

	@Test
	void tenSitesAnOwnerAndNoMoreAlsoAtOnce() throws Exception {
		try (ExecutorService many = Executors.newFixedThreadPool(8)) {
			List<Callable<Boolean>> calls = IntStream.range(0, 20).<Callable<Boolean>>mapToObj(i -> () -> {
				try {
					service.create(wanted("Site " + i, 51.05, 13.74), "");
					return true;
				} catch (SiteRefusedException e) {
					return false;
				}
			}).toList();
			many.invokeAll(calls);
		}
		assertThat(service.sites()).hasSize(SiteAdministration.MAX_SITES);
		refused("LIMIT", () -> service.create(wanted("One more", 51.05, 13.74), ""));

		service.remove(service.sites().getFirst().getId());
		service.create(wanted("One more", 51.05, 13.74), "");
		owner = "bert";
		service.create(wanted("Bert's first", 51.05, 13.74), "");
	}

	@Test
	void aForeignSiteIsUnknownToEveryOperationAndStaysAsItIs() {
		String id = service.create(wanted("Home", 51.05, 13.74), "").getId();
		owner = "bert";

		assertThatThrownBy(() -> service.rename(id, "Mine")).isInstanceOf(UnknownSiteException.class);
		assertThatThrownBy(() -> service.assignStation(id, "next")).isInstanceOf(UnknownSiteException.class);
		assertThatThrownBy(() -> service.assignStation(id, "")).isInstanceOf(UnknownSiteException.class);
		assertThatThrownBy(() -> service.addStation(id, "next")).isInstanceOf(UnknownSiteException.class);
		assertThatThrownBy(() -> service.dropStation(id, "next")).isInstanceOf(UnknownSiteException.class);
		assertThatThrownBy(() -> service.remove(id)).isInstanceOf(UnknownSiteException.class);

		owner = "anna";
		assertThat(service.sites()).singleElement().satisfies(s -> {
			assertThat(s.getName()).isEqualTo("Home");
			assertThat(station(s)).isEqualTo("near");
		});
		assertThat(service.rename(id, "Garden").getName()).isEqualTo("Garden");
		service.remove(id);
		assertThat(registry.list()).isEmpty();
	}

	@Test
	void whoeverReadsTheSitesHearsOfEveryChangeAndNobodyElse() {
		List<String> heard = heardBy("anna");
		List<String> others = heardBy("bert");
		String id = service.create(wanted("Home", 51.05, 13.74), "").getId();
		assertThat(heard).hasSize(2);
		service.rename(id, "House");
		assertThat(heard).hasSize(3);
		service.assignStation(id, "");
		assertThat(heard).hasSize(4);
		service.remove(id);
		assertThat(heard).hasSize(5).containsOnly("");
		assertThat(others).as("that it stands").containsExactly("");
	}

	private List<String> heardBy(String who) {
		List<String> heard = new ArrayList<>();
		announcements.of(who, id -> false).subscribe(new Flow.Subscriber<>() {
			@Override
			public void onSubscribe(Flow.Subscription given) {
				given.request(Long.MAX_VALUE);
			}

			@Override
			public void onNext(String value) {
				heard.add(value);
			}

			@Override
			public void onError(Throwable failure) {
				heard.add("error");
			}

			@Override
			public void onComplete() {
				heard.add("over");
			}
		});
		return heard;
	}

	@Test
	void aCallWithoutAVerifiedOwnerIsRefusedByEveryOperation() {
		String id = service.create(wanted("Home", 51.05, 13.74), "").getId();
		SiteAdministrationComponent real = new SiteAdministrationComponent(new TokenCaller(), registry, ingest, places, announcements);
		try {
			for (Runnable call : List.<Runnable>of(real::sites, () -> real.propose(place(51.05, 13.74), 3),
					() -> real.create(wanted("x", 51.05, 13.74), ""), () -> real.rename(id, "x"), () -> real.assignStation(id, "next"),
					() -> real.findPlaces(F.createPlace(), 3), () -> real.addStation(id, "next"), () -> real.dropStation(id, "next"),
					() -> real.remove(id))) {
				assertThatThrownBy(call::run).isInstanceOf(SecurityException.class);
			}
		} finally {
			real.deactivate();
		}
		assertThat(registry.list()).hasSize(1);
	}

	private static Site wanted(String name, double latitude, double longitude) {
		Site site = F.createSite();
		site.setName(name);
		site.setPosition(place(latitude, longitude));
		return site;
	}

	private static GeoPosition place(double latitude, double longitude) {
		GeoPosition p = F.createGeoPosition();
		p.setLatitude(latitude);
		p.setLongitude(longitude);
		return p;
	}

	private static void refused(String reason, Runnable call) {
		assertThatThrownBy(call::run).isInstanceOf(SiteRefusedException.class).hasMessageStartingWith(reason + ": ");
	}

	private static List<String> stations(Site site) {
		return site.getBindings().stream().map(b -> ((StationBinding) b).getStation().getId()).toList();
	}

	private static String station(Site site) {
		assertThat(site.getBindings()).as("the chosen station only").hasSize(1);
		return ((StationBinding) site.getBindings().getFirst()).getStation().getId();
	}

	/** Three stations, two of them within reach of 51.05, 13.74. */
	private static final class Stations implements SiteBindingResolver {

		private static final List<StationBinding> ALL = List.of(station("near", 51.1), station("next", 51.3), station("far", 60), station("other", 61));

		@Override
		public String providerId() {
			return "dwd";
		}

		@Override
		public String productId() {
			return "MOSMIX_L";
		}

		@Override
		public List<SourceBinding> resolve(Site site, int max) {
			return ALL.stream().map(b -> bound(site, b)).filter(b -> b.getDistanceMeters() < 150_000).limit(max).toList();
		}

		@Override
		public Optional<SourceBinding> bind(Site site, String locationId) {
			return ALL.stream().filter(b -> b.getStation().getId().equals(locationId)).findFirst().map(b -> bound(site, b));
		}

		private static SourceBinding bound(Site site, StationBinding template) {
			StationBinding b = station(template.getStation().getId(), template.getStation().getPosition().getLatitude());
			b.setDistanceMeters(Geo.distanceMeters(site.getPosition(), b.getStation().getPosition()));
			return b;
		}

		private static StationBinding station(String id, double latitude) {
			StationBinding b = F.createStationBinding();
			b.setProviderId("dwd");
			b.setProductId("MOSMIX_L");
			b.setStation(F.createStation());
			b.getStation().setId(id);
			GeoPosition p = F.createGeoPosition();
			p.setLatitude(latitude);
			p.setLongitude(13.74);
			b.getStation().setPosition(p);
			return b;
		}
	}

}
