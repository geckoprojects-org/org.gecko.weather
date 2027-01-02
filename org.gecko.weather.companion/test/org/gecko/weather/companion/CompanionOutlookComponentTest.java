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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.StationReceiver;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherConnection.State;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.BindingOrigin;
import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.MeasurementKind;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceBinding;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.Station;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.outlook.Outlooks;
import org.gecko.weather.outlook.model.outlook.ForecastStation;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.SiteEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CompanionOutlookComponentTest {

	private static final String ANNA = Connections.nameOf("anna");
	private static final String BERT = Connections.nameOf("bert");
	private static final Instant NINE = Instant.parse("2026-12-29T09:00:00Z");

	private final SiteRegistry registry = mock(SiteRegistry.class);
	private final WeatherService weather = mock(WeatherService.class);
	private final Connections connections = mock(Connections.class);
	private final List<Site> sites = new ArrayList<>();
	private final Clock clock = mock(Clock.class);
	private final StationReceiver receiver = mock(StationReceiver.class);
	private final OwnStation station = mock(OwnStation.class);
	private String caller = "anna";
	private CompanionOutlookComponent service;
	private StationSiteComponent stationSite;

	@TempDir
	Path tmp;

	@BeforeEach
	void setUp() {
		when(registry.list()).thenReturn(sites);
		when(weather.report(anyString())).thenReturn(Optional.empty());
		when(connections.state(anyString())).thenReturn(State.CONNECTED);
		when(connections.clientId(anyString())).thenReturn(Optional.empty());
		when(station.site()).thenReturn(Optional.empty());
		StationChoices choices = choices();
		stationSite = new StationSiteComponent(registry, choices, () -> caller);
		service = new CompanionOutlookComponent(registry, weather, connections, station, choices, () -> caller,
				new Outlooks(24, 7, 6, ZoneOffset.UTC, Clock.fixed(NINE, ZoneOffset.UTC)), clock);
		when(clock.instant()).thenReturn(NINE);
		when(receiver.lastTest()).thenReturn(Optional.empty());
		service.receiver = receiver;
		sites.add(site("default/dresden", 51.05, "10487"));
		sites.add(site(ANNA + "/cabin", 50.8, "10577"));
		sites.add(site(BERT + "/boat", 53.5, "10147"));
		sites.add(site("local", 52, "10381"));
	}

	@Test
	void everybodySeesTheSharedSitesAndTheirOwn() {
		assertThat(ids()).containsExactly("default/dresden", ANNA + "/cabin");
		caller = "bert";
		assertThat(ids()).containsExactly("default/dresden", BERT + "/boat");
		for (String other : new String[] { "carl", "", null }) {
			caller = other;
			assertThat(ids()).containsExactly("default/dresden");
		}
	}

	@Test
	void theSiteOfSomebodyElseIsUnknownAndItsReportNotEvenRead() {
		for (String id : new String[] { BERT + "/boat", "local", "nowhere", null }) {
			assertThatThrownBy(() -> service.outlook(id)).isInstanceOf(UnknownSiteException.class);
		}
		caller = null;
		assertThatThrownBy(() -> service.outlook(ANNA + "/cabin")).isInstanceOf(UnknownSiteException.class);
		verify(weather, never()).report(anyString());
		assertThat(service.outlook("default/dresden").getSiteId()).isEqualTo("default/dresden");
	}

	@Test
	void theSamePlaceIsShownOnceWithTheNewerForecast() {
		sites.add(site(ANNA + "/home", 51.0505, "10487"));
		assertThat(ids()).containsExactly(ANNA + "/cabin", ANNA + "/home");
		report("default/dresden", NINE);
		report(ANNA + "/home", NINE.minusSeconds(3600));
		assertThat(service.outlook(ANNA + "/home").getFetchedAt()).isEqualTo(Date.from(NINE));
		assertThat(service.outlook(ANNA + "/home").getSiteName()).isEqualTo(ANNA + "/home");
		report(ANNA + "/home", NINE.plusSeconds(3600));
		assertThat(service.outlook(ANNA + "/home").getFetchedAt()).isEqualTo(Date.from(NINE.plusSeconds(3600)));
		caller = "bert";
		assertThat(ids()).as("no trace of it for others").containsExactly("default/dresden", BERT + "/boat");
		assertThat(service.outlook("default/dresden").getFetchedAt()).isEqualTo(Date.from(NINE));
	}

	@Test
	void aStationAddedInOneConnectionStandsThereInBoth() {
		sites.add(site(ANNA + "/home", 51.0505, "10487"));
		sites.getLast().getBindings().add(added("10488"));
		report("default/dresden", NINE);
		report(ANNA + "/home", NINE.minusSeconds(3600));
		weather.report(ANNA + "/home").orElseThrow().getDatasets().add(dataset("10488", NINE.minusSeconds(3600)));
		for (String id : new String[] { ANNA + "/home", "default/dresden" }) {
			Outlook o = service.outlook(id);
			assertThat(o.getStations()).as(id).extracting(ForecastStation::getStationId).containsExactly("10487", "10488");
			assertThat(o.getStations()).extracting(ForecastStation::getIssuedAt).containsExactly(Date.from(NINE), Date.from(NINE.minusSeconds(3600)));
		}
		caller = "bert";
		assertThat(service.outlook("default/dresden").getStations()).as("anna's alone").hasSize(1);
		assertThat(weather.report("default/dresden").orElseThrow().getDatasets()).as("nothing is mixed into what is stored").hasSize(1);
		assertThat(sites.getFirst().getBindings()).hasSize(1);
	}

	@Test
	void theStationAloneTakesTheForecastOfTheSitesOwnStation() {
		station(51.15);
		sites.getFirst().getBindings().add(added("10488"));
		report("default/dresden", NINE);
		weather.report("default/dresden").orElseThrow().getDatasets().addFirst(dataset("10488", NINE));
		Outlook o = service.outlook("station");
		assertThat(o.getStations()).extracting(ForecastStation::getStationId).containsExactly("10487", "10488");
		assertThat(o.getStations()).extracting(ForecastStation::isCompared).containsExactly(false, true);
		assertThat(o.getSiteId()).isEqualTo("station");
	}

	@Test
	void everybodyIsToldWhereTheWayToTheStationIsInterrupted() {
		assertThat(service.sites().getStationActivity()).as("no station").isNull();
		station(51.055);
		caller = null;
		assertActivity("UNREACHABLE");
		when(receiver.isConnected()).thenReturn(true);
		assertActivity("OFFLINE");
		when(receiver.isOnline()).thenReturn(true);
		when(receiver.lastTest()).thenReturn(Optional.of(NINE));
		assertActivity("ACTIVE");
		when(clock.instant()).thenReturn(NINE.plusSeconds(600));
		assertActivity("ACTIVE");
		when(clock.instant()).thenReturn(NINE.plusSeconds(601));
		assertActivity("SILENT");
		when(receiver.lastTest()).thenReturn(Optional.of(NINE.plusSeconds(500)));
		assertActivity("TESTING");
		when(receiver.isConnected()).thenReturn(false);
		assertActivity("UNREACHABLE");
		assertThat(service.sites().getStationLastSeen()).isEqualTo(Date.from(NINE));

		when(weather.report(OwnStation.SITE)).thenReturn(Optional.empty());
		when(receiver.isConnected()).thenReturn(true);
		when(receiver.lastTest()).thenReturn(Optional.empty());
		assertActivity("SILENT");
		assertThat(service.sites().getStationLastSeen()).as("never").isNull();
		service.receiver = null;
		assertActivity("UNREACHABLE");
	}

	private void assertActivity(String expected) {
		assertThat(service.sites().getStationActivity()).isEqualTo(expected);
	}

	@Test
	void twoPlacesWithOneStationOrOnePlaceWithTwoStationsStayTwo() {
		sites.add(site(ANNA + "/across", 51.06, "10487"));
		sites.add(site(ANNA + "/other", 51.05, "10488"));
		assertThat(ids()).contains("default/dresden", ANNA + "/across", ANNA + "/other");
	}

	@Test
	void theStateIsThatOfTheConnectionThePageRestsOn() {
		when(connections.clientId("anna")).thenReturn(Optional.of("access-anna"));
		when(connections.state(ANNA)).thenReturn(State.FAILED);
		assertThat(service.sites().getConnection()).as("the shared sites are fine").isEqualTo("CONNECTED");
		when(connections.state("default")).thenReturn(State.FAILED);
		when(connections.state(ANNA)).thenReturn(State.CONNECTED);
		sites.removeIf(s -> s.getId().startsWith("default/"));
		assertThat(service.sites().getConnection()).as("nothing is shared").isEqualTo("CONNECTED");
		caller = "carl";
		assertThat(service.sites().getConnection()).isEqualTo("FAILED");
	}

	@Test
	void aSiteSaysHowTheConnectionItComesThroughIs() {
		when(connections.clientId("anna")).thenReturn(Optional.of("access-anna"));
		when(connections.state(ANNA)).thenReturn(State.REFUSED);
		when(connections.lastContact(ANNA)).thenReturn(Optional.of(NINE));
		when(connections.keptUntil(ANNA)).thenReturn(Optional.of(NINE.plusSeconds(60)));
		SiteEntry cabin = entry(ANNA + "/cabin");
		assertThat(cabin.getConnection()).isEqualTo("REFUSED");
		assertThat(cabin.isOwnConnection()).isTrue();
		assertThat(cabin.getLastContact()).isEqualTo(Date.from(NINE));
		assertThat(cabin.getKeptUntil()).isEqualTo(Date.from(NINE.plusSeconds(60)));
		assertThat(entry("default/dresden").getKeptUntil()).isNull();
		assertThat(entry("default/dresden").getConnection()).as("the other one is fine").isEqualTo("CONNECTED");
		assertThat(entry("default/dresden").isOwnConnection()).isFalse();

		sites.add(site(ANNA + "/home", 51.0505, "10487"));
		assertThat(entry(ANNA + "/home").getConnection()).as("the same place still comes through the shared one").isEqualTo("CONNECTED");
		when(connections.state("default")).thenReturn(State.FAILED);
		assertThat(entry(ANNA + "/home").getConnection()).isEqualTo("REFUSED");
	}

	@Test
	void theStationStandsBesideTheForecastOfASiteAroundItForEverybody() {
		station(51.055);
		report("default/dresden", NINE);
		for (String somebody : new String[] { "anna", "bert", null }) {
			caller = somebody;
			assertThat(ids()).doesNotContain("station");
			Outlook o = service.outlook("default/dresden");
			assertThat(o.getObservation().getTemperature()).isEqualTo(4.5);
			assertThat(o.getFetchedAt()).isEqualTo(Date.from(NINE));
		}
		caller = "anna";
		assertThat(service.outlook(ANNA + "/cabin").getObservation()).as("28 km away").isNull();
		assertThat(weather.report("default/dresden").orElseThrow().getDatasets()).as("nothing is mixed into what is stored").hasSize(1);
	}

	@Test
	void aStationWithoutASiteAroundItIsAPlaceOfItsOwn() {
		station(51.15);
		report("default/dresden", NINE);
		assertThat(ids()).containsExactly("default/dresden", "station", ANNA + "/cabin");
		assertThat(service.outlook("default/dresden").getObservation()).isNull();
		Outlook o = service.outlook("station");
		assertThat(o.getObservation().getTemperature()).isEqualTo(4.5);
		assertThat(o.getFetchedAt()).as("the forecast of the nearest site").isEqualTo(Date.from(NINE));
		sites.clear();
		assertThat(ids()).containsExactly("station");
		assertThat(service.outlook("station").getFetchedAt()).isNull();
		assertThat(service.outlook("station").getObservation().getTemperature()).isEqualTo(4.5);
	}

	@Test
	void theStationTakesNoForecastFromASiteTheCallerDoesNotSee() {
		station(53.5);
		report(BERT + "/boat", NINE);
		assertThat(service.outlook("station").getFetchedAt()).as("anna").isNull();
		assertThat(ids()).contains("station");
		caller = "bert";
		assertThat(ids()).doesNotContain("station");
		assertThat(service.outlook(BERT + "/boat").getObservation()).isNotNull();
	}

	@Test
	void theStationStandsWhereItsCallerWantsItHoweverFar() {
		station(51.055);
		report("default/dresden", NINE);
		report(ANNA + "/cabin", NINE);
		assertThat(service.sites().getStationName()).isEqualTo("station");
		assertThat(service.sites().getStationSiteId()).isEqualTo("default/dresden");
		assertThat(service.sites().isStationChosen()).isFalse();

		stationSite.assign(ANNA + "/cabin");

		assertThat(ids()).containsExactly("default/dresden", ANNA + "/cabin");
		assertThat(service.sites().getStationSiteId()).isEqualTo(ANNA + "/cabin");
		assertThat(service.sites().isStationChosen()).isTrue();
		assertThat(service.outlook("default/dresden").getObservation()).as("in one place only").isNull();
		Outlook cabin = service.outlook(ANNA + "/cabin");
		assertThat(cabin.getObservation().getTemperature()).isEqualTo(4.5);
		assertThat(cabin.getSources()).filteredOn(n -> "ecowitt".equals(n.getProviderId())).singleElement()
				.satisfies(n -> assertThat(n.getDistanceMeters()).as("it says how far").isBetween(28_000.0, 29_000.0));
		caller = "bert";
		assertThat(service.sites().getStationSiteId()).as("nobody else's").isEqualTo("default/dresden");
		assertThat(service.outlook("default/dresden").getObservation()).isNotNull();
	}

	@Test
	void theStationCanStandAloneAndFollowTheDistanceAgain() {
		station(51.055);
		stationSite.assign("station");
		assertThat(ids()).contains("station");
		assertThat(service.outlook("default/dresden").getObservation()).isNull();
		assertThat(service.outlook("station").getObservation()).isNotNull();
		stationSite.assign("");
		assertThat(ids()).doesNotContain("station");
		assertThat(service.sites().isStationChosen()).isFalse();
	}

	@Test
	void aChoiceLastsAndWaitsForItsSite() {
		station(51.055);
		stationSite.assign(ANNA + "/cabin");
		assertThat(choices().get("anna")).as("after a restart").contains(ANNA + "/cabin");
		Site cabin = sites.remove(1);
		assertThat(service.sites().getStationSiteId()).isEqualTo("default/dresden");
		assertThat(service.sites().isStationChosen()).isFalse();
		sites.add(cabin);
		assertThat(service.sites().getStationSiteId()).isEqualTo(ANNA + "/cabin");
		new OwnerDataComponent(connections, choices()).forget("anna");
		assertThat(choices().get("anna")).isEmpty();
	}

	@Test
	void aPlaceChosenAsSharedStaysChosenUnderItsOwnName() {
		station(50);
		stationSite.assign("default/dresden");
		sites.add(site(ANNA + "/home", 51.0505, "10487"));
		assertThat(service.sites().getStationSiteId()).isEqualTo(ANNA + "/home");
		assertThat(service.outlook(ANNA + "/home").getObservation()).isNotNull();
		assertThat(service.outlook("default/dresden").getObservation()).as("the same place, asked for by its other name").isNotNull();
	}

	@Test
	void onlyASiteOneSeesCanBeChosenAndOnlyByAPerson() {
		station(51.055);
		for (String id : new String[] { BERT + "/boat", "local", "nowhere" }) {
			assertThatThrownBy(() -> stationSite.assign(id)).isInstanceOf(UnknownSiteException.class);
		}
		caller = null;
		assertThatThrownBy(() -> stationSite.assign("default/dresden")).isInstanceOf(SecurityException.class);
		assertThat(service.outlook("default/dresden").getObservation()).as("seen without a name").isNotNull();
	}

	private StationChoices choices() {
		Connections.Config config = mock(Connections.Config.class);
		when(config.folder()).thenReturn(tmp.toString());
		return new StationChoices(config);
	}

	private void station(double latitude) {
		Site site = site(OwnStation.SITE, latitude, "x");
		site.getBindings().clear();
		when(station.site()).thenReturn(Optional.of(site));
		MeasuredValue v = WeatherFactory.eINSTANCE.createMeasuredValue();
		v.setKind(MeasurementKind.AIR_TEMPERATURE);
		v.setValidAt(NINE);
		v.setValue(4.5);
		SourceDataset d = WeatherFactory.eINSTANCE.createSourceDataset();
		d.setProviderId("ecowitt");
		d.setProductId("WS90");
		d.setOrigin(Origin.LOCAL_STATION);
		d.setIssuedAt(NINE);
		d.getValues().add(v);
		WeatherReport report = WeatherFactory.eINSTANCE.createWeatherReport();
		report.getDatasets().add(d);
		when(weather.report(OwnStation.SITE)).thenReturn(Optional.of(report));
	}

	private SiteEntry entry(String id) {
		return service.sites().getSites().stream().filter(s -> s.getId().equals(id)).findFirst().orElseThrow();
	}

	private List<String> ids() {
		return service.sites().getSites().stream().map(SiteEntry::getId).toList();
	}

	private void report(String id, Instant issued) {
		WeatherReport report = WeatherFactory.eINSTANCE.createWeatherReport();
		report.getDatasets().add(dataset("10487", issued));
		when(weather.report(id)).thenReturn(Optional.of(report));
	}

	private static SourceDataset dataset(String stationId, Instant issued) {
		SourceDataset d = WeatherFactory.eINSTANCE.createSourceDataset();
		d.setProviderId("dwd");
		d.setProductId("MOSMIX_L");
		d.setStationId(stationId);
		d.setIssuedAt(issued);
		d.setRetrievedAt(issued);
		return d;
	}

	private static SourceBinding added(String stationId) {
		SourceBinding binding = site("x", 51, stationId).getBindings().getFirst();
		binding.setRank(1);
		binding.setOrigin(BindingOrigin.MANUAL);
		return binding;
	}

	private static Site site(String id, double latitude, String stationId) {
		Site site = WeatherFactory.eINSTANCE.createSite();
		site.setId(id);
		site.setName(id);
		site.setActive(true);
		GeoPosition position = WeatherFactory.eINSTANCE.createGeoPosition();
		position.setLatitude(latitude);
		position.setLongitude(13.74);
		site.setPosition(position);
		Station station = WeatherFactory.eINSTANCE.createStation();
		station.setId(stationId);
		StationBinding binding = WeatherFactory.eINSTANCE.createStationBinding();
		binding.setProviderId("dwd");
		binding.setProductId("MOSMIX_L");
		binding.setStation(station);
		site.getBindings().add(binding);
		return site;
	}

}
