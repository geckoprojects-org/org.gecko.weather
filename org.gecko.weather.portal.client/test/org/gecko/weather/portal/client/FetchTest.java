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
package org.gecko.weather.portal.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;

import org.gecko.weather.api.Reports;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.core.CoreSettings;
import org.gecko.weather.core.ReportAssembler;
import org.gecko.weather.core.SolarDatasets;
import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.MeasurementKind;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.repository.file.XmiFolderRepository;
import org.gecko.weather.sites.ShortForm;
import org.gecko.weather.sites.SiteWeather;
import org.gecko.weather.solar.SpaSolarService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Against the real file repository and report assembly; only the server is made up. */
class FetchTest {

	private static final Instant NINE = Instant.parse("2026-12-28T09:00:00Z");
	private static final Instant THREE = Instant.parse("2026-12-28T15:00:00Z");

	@TempDir
	Path tmp;

	private final SiteWeather server = mock(SiteWeather.class);
	private XmiFolderRepository repository;
	private Fetch fetch;

	@BeforeEach
	void setUp() {
		repository = new XmiFolderRepository(tmp);
		fetch = at("default", THREE);
	}

	@Test
	void aSiteIsStoredWithItsValuesWholeAndTheSunComputed() {
		list(site("home"));
		offer("home", dataset("10487", NINE));

		assertThat(fetch.run(server)).isEqualTo(1);

		Site stored = repository.loadSite("default/home").orElseThrow();
		assertThat(stored.isActive()).isTrue();
		assertThat(stored.getName()).isEqualTo("Home");
		assertThat(stored.getAttributes().get(Fetch.FETCHED_AT)).isEqualTo(THREE.toString());
		SourceDataset mosmix = mosmix("default/home").getFirst();
		assertThat(mosmix.getValues()).singleElement().satisfies(v -> {
			assertThat(v.getValue()).isEqualTo(4.5);
			assertThat(v.getProvenance().getIssuedAt()).as("said once on the way, whole again here").isEqualTo(NINE);
		});
		assertThat(Reports.dataset(repository.loadReport("default/home").orElseThrow(), "gecko", "solar")).isPresent();
	}

	@Test
	void aDatasetIsFetchedOnceUntilANewerOneIsIssuedAlsoAfterARestart() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		assertThat(fetch.run(server)).isZero();
		assertThat(at("default", THREE).run(server)).as("a new process").isZero();
		verify(server, times(1)).dataset(any(), any(), any(), any());

		offer("home", dataset("10487", THREE));
		assertThat(fetch.run(server)).isEqualTo(1);
		assertThat(mosmix("default/home")).extracting(SourceDataset::getIssuedAt).containsExactly(THREE);
	}

	@Test
	void headersAreAskedForWhenSomethingNewIsExpected() {
		Instant got = NINE.plus(Duration.ofHours(2));
		Clock clock = mock(Clock.class);
		Fetch patient = new Fetch("default", repository,
				new ReportAssembler(repository, new SolarDatasets(new SpaSolarService(Clock.systemUTC())), CoreSettings.DEFAULTS, clock), clock);
		Site home = site("home");
		list(home);
		offer("home", promised("10487", NINE, got));
		int[] asked = { 0 };
		IntPredicate asks = minutes -> {
			when(clock.instant()).thenReturn(got.plus(Duration.ofMinutes(minutes)));
			patient.run(server);
			int before = asked[0];
			asked[0] = (int) mockingDetails(server).getInvocations().stream().filter(i -> "datasets".equals(i.getMethod().getName())).count();
			return asked[0] > before;
		};
		assertThat(asks.test(1)).isTrue();
		assertThat(asks.test(6)).as("the next is hours away").isFalse();
		assertThat(asks.test(60)).isFalse();
		assertThat(asks.test(61)).as("once an hour all the same").isTrue();
		assertThat(asks.test(66)).isFalse();
		home.setName("Renamed");
		assertThat(asks.test(70)).as("the site has changed").isTrue();
		assertThat(asks.test(340)).isTrue();
		assertThat(asks.test(344)).isFalse();
		assertThat(asks.test(345)).as("a quarter before it is due").isTrue();
		assertThat(asks.test(350)).as("until it is there").isTrue();
		offer("home", promised("10487", THREE, got.plus(Duration.ofMinutes(354))));
		assertThat(asks.test(355)).isTrue();
		assertThat(mosmix("default/home")).extracting(SourceDataset::getIssuedAt).containsExactly(THREE);
		assertThat(asks.test(360)).isFalse();
	}

	@Test
	void aStationWithoutADatasetYetIsAskedForEveryRound() {
		Site home = site("home");
		StationBinding binding = WeatherFactory.eINSTANCE.createStationBinding();
		binding.setStation(WeatherFactory.eINSTANCE.createStation());
		binding.getStation().setId("10488");
		home.getBindings().add(binding);
		assertThat(Fetch.nextAsked(home, List.of(promised("10487", NINE, THREE)), THREE)).isBefore(THREE);
		assertThat(Fetch.nextAsked(home, List.of(promised("10488", NINE, THREE)), THREE)).isEqualTo(THREE.plus(Fetch.AT_LEAST));
		assertThat(Fetch.nextAsked(home, List.of(), THREE)).isBefore(THREE);
	}

	@Test
	void whileTheServerAnnouncesItIsAskedOnlyForWhatIsOverdueAndEverMoreRarely() {
		Clock clock = mock(Clock.class);
		Fetch told = new Fetch("default", repository,
				new ReportAssembler(repository, new SolarDatasets(new SpaSolarService(Clock.systemUTC())), CoreSettings.DEFAULTS, clock), clock);
		told.announced(Duration.ofMinutes(30));
		Site home = site("home");
		list(home);
		offer("home", promised("10487", NINE, NINE));
		List<Integer> asked = new ArrayList<>();
		when(server.datasets("home")).thenAnswer(i -> {
			asked.add((int) Duration.between(NINE, clock.instant()).toMinutes());
			return List.of(ShortForm.header(promised("10487", NINE, NINE)));
		});
		for (int minutes = 0; minutes <= 600; minutes += 5) {
			when(clock.instant()).thenReturn(NINE.plus(Duration.ofMinutes(minutes)));
			if (minutes == 100) {
				told.look("office");
			}
			if (minutes == 200) {
				told.look("home");
			}
			told.run(server);
		}
		assertThat(asked).as("when announced, half an hour after it was due, then less and less")
				.containsExactly(0, 200, 390, 395, 405, 425, 465, 525, 585);
	}

	private static SourceDataset promised(String station, Instant issued, Instant retrieved) {
		SourceDataset d = dataset(station, issued);
		d.setRetrievedAt(retrieved);
		d.setExpectedRefresh(Duration.ofHours(6));
		return d;
	}

	@Test
	void whatIsPurgedStaysPurgedAlsoWithARoundUnderWay() {
		list(site("home"), site("office"));
		offer("home", dataset("10487", NINE));
		offer("office", dataset("10487", NINE));
		at("other", THREE).run(server);
		when(server.datasets("office")).thenAnswer(call -> {
			fetch.purge();
			return List.of(dataset("10487", NINE));
		});

		assertThatThrownBy(() -> fetch.run(server)).isInstanceOf(IllegalStateException.class);

		assertThat(repository.loadSites()).extracting(Site::getId).containsExactlyInAnyOrder("other/home", "other/office");
		assertThat(repository.loadReport("default/home")).isEmpty();
	}

	@Test
	void aServerThatIsAwayChangesNothing() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		when(server.sites()).thenThrow(new IllegalStateException("away"));

		assertThatThrownBy(() -> at("default", THREE.plus(Duration.ofDays(30))).run(server)).hasMessage("away");

		assertThat(repository.loadSite("default/home").orElseThrow().isActive()).isTrue();
		assertThat(mosmix("default/home")).hasSize(1);
	}

	@Test
	void aSiteNoLongerListedIsOffAtOnceAndDeletedAfterSevenDays() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);

		list();
		fetch.run(server);
		assertThat(repository.loadSite("default/home").orElseThrow().isActive()).isFalse();
		at("default", THREE.plus(Duration.ofDays(6))).run(server);
		assertThat(repository.loadReport("default/home")).as("six days later").isPresent();
		at("default", THREE.plus(Duration.ofDays(8))).run(server);
		assertThat(repository.loadSite("default/home")).isEmpty();
		assertThat(repository.loadReport("default/home")).isEmpty();
	}

	@Test
	void aSiteListedAgainIsBackWithoutAFetch() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		list();
		fetch.run(server);

		list(site("home"));
		assertThat(fetch.run(server)).isZero();

		Site stored = repository.loadSite("default/home").orElseThrow();
		assertThat(stored.isActive()).isTrue();
		assertThat(stored.getAttributes().containsKey(Fetch.GONE_SINCE)).isFalse();
	}

	@Test
	void theDatasetOfAFormerStationGoes() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		offer("home", dataset("10488", NINE));

		fetch.run(server);

		assertThat(mosmix("default/home")).extracting(SourceDataset::getStationId).containsExactly("10488");
	}

	@Test
	void aServerThatHasNothingYetTakesNothingAway() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		when(server.datasets("home")).thenReturn(List.of());

		fetch.run(server);

		assertThat(mosmix("default/home")).hasSize(1);
	}

	@Test
	void aProductTheServerSaysNothingAboutTakesNoOtherAway() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		SourceDataset uv = dataset(null, THREE);
		uv.setProductId("UVI");
		SourceDataset header = ShortForm.header(uv);
		when(server.datasets("home")).thenReturn(List.of(header));
		when(server.dataset("home", "dwd", "UVI", null)).thenAnswer(i -> ShortForm.shorten(uv));

		assertThat(fetch.run(server)).as("a product without stations").isEqualTo(1);
		assertThat(fetch.run(server)).isZero();

		assertThat(repository.loadReport("default/home").orElseThrow().getDatasets()).extracting(SourceDataset::getProductId)
				.contains("MOSMIX_L", "UVI");
	}

	@Test
	void aSiteThatFailsKeepsNoOtherFromBeingFetchedAndIsNotGone() {
		list(site("broken"), site("home"));
		offer("broken", dataset("10487", NINE));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		when(server.datasets("broken")).thenThrow(new IllegalStateException("no"));
		offer("home", dataset("10487", THREE));

		assertThatThrownBy(() -> fetch.run(server)).hasMessage("no");

		assertThat(mosmix("default/home")).extracting(SourceDataset::getIssuedAt).containsExactly(THREE);
		assertThat(repository.loadSite("default/broken").orElseThrow().isActive()).isTrue();
	}

	@Test
	void aSiteRemovedInBetweenDoesNotSpoilTheRound() {
		list(site("gone"), site("home"));
		offer("home", dataset("10487", NINE));
		when(server.datasets("gone")).thenThrow(new UnknownSiteException("gone"));

		fetch.run(server);

		assertThat(repository.loadSites()).extracting(Site::getId).containsExactly("default/home");
	}

	@Test
	void whatIsNotOfThisConnectionIsLeftAlone() {
		Site own = site("roof");
		repository.saveSite(own);
		SiteWeather other = mock(SiteWeather.class);
		Site home = site("home");
		when(other.sites()).thenReturn(List.of(home));
		at("anna", THREE).run(other);
		list();

		fetch.run(server);

		assertThat(repository.loadSites()).allMatch(Site::isActive).extracting(Site::getId).containsExactly("anna/home", "roof");
		verify(server, never()).datasets(any());
	}

	@Test
	void supersededIssuesAreKeptForSevenDaysOnly() {
		list(site("home"));
		offer("home", dataset("10487", NINE));
		fetch.run(server);
		offer("home", dataset("10487", THREE));
		fetch.run(server);
		assertThat(repository.loadArchive("default/home", "dwd", "MOSMIX_L", Instant.EPOCH, Instant.MAX)).hasSize(1);

		Instant later = THREE.plus(Duration.ofDays(8));
		offer("home", dataset("10487", later));
		at("default", later).run(server);

		assertThat(repository.loadArchive("default/home", "dwd", "MOSMIX_L", Instant.EPOCH, Instant.MAX)).isEmpty();
	}

	private Fetch at(String connection, Instant now) {
		Clock clock = Clock.fixed(now, ZoneOffset.UTC);
		return new Fetch(connection, repository,
				new ReportAssembler(repository, new SolarDatasets(new SpaSolarService(clock)), CoreSettings.DEFAULTS, clock), clock);
	}

	private List<SourceDataset> mosmix(String id) {
		return repository.loadReport(id).orElseThrow().getDatasets().stream().filter(d -> "MOSMIX_L".equals(d.getProductId())).toList();
	}

	private void list(Site... sites) {
		when(server.sites()).thenReturn(List.of(sites));
	}

	private void offer(String site, SourceDataset full) {
		SourceDataset header = ShortForm.header(full);
		when(server.datasets(site)).thenReturn(List.of(header));
		// a new object every time, as over the wire: the caller makes it whole in place
		when(server.dataset(eq(site), eq("dwd"), eq("MOSMIX_L"), eq(full.getStationId()))).thenAnswer(i -> ShortForm.shorten(full));
	}

	private static Site site(String id) {
		Site site = WeatherFactory.eINSTANCE.createSite();
		site.setId(id);
		site.setName(id.substring(0, 1).toUpperCase() + id.substring(1));
		site.setTimeZone("Europe/Berlin");
		GeoPosition position = WeatherFactory.eINSTANCE.createGeoPosition();
		position.setLatitude(51.05);
		position.setLongitude(13.74);
		site.setPosition(position);
		return site;
	}

	private static SourceDataset dataset(String station, Instant issued) {
		SourceDataset d = WeatherFactory.eINSTANCE.createSourceDataset();
		d.setProviderId("dwd");
		d.setProductId("MOSMIX_L");
		d.setStationId(station);
		d.setOrigin(Origin.STATION);
		d.setIssuedAt(issued);
		d.setHorizonStart(issued);
		d.setHorizonEnd(issued.plus(Duration.ofHours(6)));
		MeasuredValue v = WeatherFactory.eINSTANCE.createMeasuredValue();
		v.setKind(MeasurementKind.AIR_TEMPERATURE);
		v.setValue(4.5);
		v.setValidAt(issued.plus(Duration.ofHours(1)));
		v.setProvenance(WeatherFactory.eINSTANCE.createProvenance());
		v.getProvenance().setIssuedAt(issued);
		d.getValues().add(v);
		return d;
	}

}
