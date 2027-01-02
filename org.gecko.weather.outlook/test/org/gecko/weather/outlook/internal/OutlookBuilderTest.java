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
package org.gecko.weather.outlook.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.Optional;

import org.gecko.weather.api.WeatherConstants;
import org.gecko.weather.model.weather.BindingOrigin;
import org.gecko.weather.model.weather.DayInfo;
import org.gecko.weather.model.weather.GridCell;
import org.gecko.weather.model.weather.Level;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.MeasurementKind;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.Station;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.Statistic;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.outlook.model.outlook.DayOutlook;
import org.gecko.weather.outlook.model.outlook.ForecastStation;
import org.gecko.weather.outlook.model.outlook.HourOutlook;
import org.gecko.weather.outlook.model.outlook.MeasuredPoint;
import org.gecko.weather.outlook.model.outlook.Observation;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.SourceNote;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * The picking rule on a hand-made report: two MOSMIX stations (the rank-0 one must win), an ICON-D2
 * cell covering only the first hours, a UV dataset, the solar dataset and day events. Values encode
 * their hour so that every assertion says which value went where.
 */
class OutlookBuilderTest {

	private static final WeatherFactory F = WeatherFactory.eINSTANCE;
	private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
	/** 06:40 UTC = 08:40 in Berlin; the outlook starts at 06:00 UTC */
	private static final Instant NOW = Instant.parse("2026-10-04T06:40:00Z");
	private static final Instant T0 = Instant.parse("2026-10-04T06:00:00Z");
	private static final Duration H = Duration.ofHours(1);

	private Site site;
	private WeatherReport report;

	@BeforeEach
	void setUp() {
		site = F.createSite();
		site.setId("home");
		site.setName("Home roof");
		site.setPosition(F.createGeoPosition());
		site.getPosition().setLatitude(51.05);
		site.getPosition().setLongitude(13.74);
		site.setTimeZone("Europe/Berlin");
		site.getBindings().add(stationBinding("O457", 1));
		site.getBindings().add(stationBinding("10487", 0));

		report = F.createWeatherReport();
		report.setSiteId("home");
		report.setGeneratedAt(NOW);
		// the other station first in the report: picking must go by rank, not by order
		report.getDatasets().add(mosmix("O457", 100));
		report.getDatasets().add(mosmix("10487", 0));
		report.getDatasets().add(icon(6));
		report.getDatasets().add(uv());
		report.getDatasets().add(solar());
		report.getDays().add(day(LocalDate.of(2026, 10, 4), "2026-10-04T05:15:00Z", "2026-10-04T16:45:00Z"));
		report.getDays().add(day(LocalDate.of(2026, 10, 5), "2026-10-05T05:17:00Z", "2026-10-05T16:43:00Z"));
		report.getDays().add(day(LocalDate.of(2026, 10, 6), "2026-10-06T05:19:00Z", "2026-10-06T16:41:00Z"));
	}

	@Test
	void theSunAloneIsNoForecast() {
		report.getDatasets().removeIf(d -> d.getProviderId().equals("dwd"));
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getHours()).isEmpty();
		assertThat(o.getDays()).isEmpty();
		assertThat(o.getToday().getSunrise()).isNotNull();
	}

	@Test
	void withoutMeasurementsNowStillHasTwoHoursBeforeIt() {
		report.getDatasets().removeIf(d -> d.getOrigin() == Origin.LOCAL_STATION);
		Instant current = T0.plus(Duration.ofHours(3));
		Instant now = current.plusSeconds(600);
		assertThat(new OutlookBuilder(4, 0, 6).build(site, Optional.of(report), BERLIN, now).getHours()).hasSize(6).first()
				.satisfies(h -> assertThat(h.getTime()).isEqualTo(Date.from(current.minus(Duration.ofHours(2)))));
		assertThat(new OutlookBuilder(4, 0, 0).build(site, Optional.of(report), BERLIN, now).getHours()).hasSize(4);
		// a site just created: its forecast begins about now
		Instant early = current.minus(Duration.ofHours(1));
		report.getDatasets().forEach(d -> d.getValues().removeIf(v -> v.getValidAt().isBefore(early)));
		assertThat(new OutlookBuilder(4, 0, 6).build(site, Optional.of(report), BERLIN, now).getHours()).hasSize(5);
	}

	@Test
	void withoutAddedStationsOnlyTheSitesOwnIsNamed() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getStations()).singleElement().satisfies(s -> {
			assertThat(s.getStationId()).isEqualTo("10487");
			assertThat(s.isCompared()).isFalse();
			assertThat(s.getPoints()).isEmpty();
		});
	}

	@Test
	void anAddedStationStandsBesideWithItsOwnValues() {
		site.getBindings().getFirst().setOrigin(BindingOrigin.MANUAL);
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);

		assertThat(o.getHours().getFirst().getTemperature()).as("the hours stay those of 10487").isEqualTo(6.0);
		ForecastStation added = o.getStations().get(1);
		assertThat(added.getStationId()).isEqualTo("O457");
		assertThat(added.isCompared()).isTrue();
		assertThat(added.getPoints()).hasSize(24);
		assertThat(added.getPoints().getFirst().getTime()).isEqualTo(Date.from(T0));
		assertThat(added.getPoints().getFirst().getTemperature()).isEqualTo(106.0);
		assertThat(added.getPoints().get(6).isSetGlobalRadiation()).isTrue();
		assertThat(o.getSources()).extracting(SourceNote::getStationId).contains("10487", "O457");
	}

	@Test
	void aStationWithoutAForecastIsStillNamedAndNoOtherSpeaksForIt() {
		site.getBindings().getFirst().setOrigin(BindingOrigin.MANUAL);
		report.getDatasets().removeIf(d -> "O457".equals(d.getStationId()));
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getStations()).extracting(ForecastStation::getStationId).containsExactly("10487", "O457");
		assertThat(o.getStations().get(1).getIssuedAt()).isNull();
		assertThat(o.getStations().get(1).getPoints()).isEmpty();

		report.getDatasets().removeIf(d -> !"solar".equals(d.getProductId()) && !"gecko".equals(d.getProviderId()));
		report.getDatasets().add(mosmix("O457", 100));
		o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getStations()).extracting(ForecastStation::getStationId).containsExactly("10487", "O457");
		assertThat(o.getHours()).hasSize(24).noneMatch(HourOutlook::isSetTemperature);
		assertThat(o.getStations().get(1).getPoints()).hasSize(24);
		assertThat(o.getDays()).isEmpty();
	}

	@Test
	void fetchedAtIsTheTimeOfTheForecastThatIsShown() {
		Instant shown = NOW.minus(Duration.ofHours(30));
		report.getDatasets().get(0).setRetrievedAt(NOW);
		report.getDatasets().get(1).setRetrievedAt(shown);
		report.getDatasets().get(2).setRetrievedAt(NOW);
		OutlookBuilder builder = new OutlookBuilder(24, 2);

		assertThat(builder.build(site, Optional.of(report), BERLIN, NOW).getFetchedAt())
				.as("station 10487, not the other one and not ICON-D2").isEqualTo(Date.from(shown));
		assertThat(builder.build(site, Optional.empty(), BERLIN, NOW).getFetchedAt()).isNull();
	}

	@Test
	void hoursPickTheRank0StationIconWhereItCoversAndPeriodValuesOfTheHourAhead() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);

		assertThat(o.getSiteId()).isEqualTo("home");
		assertThat(o.getSiteName()).isEqualTo("Home roof");
		assertThat(o.getTimeZone()).isEqualTo("Europe/Berlin");
		assertThat(o.getGeneratedAt()).isEqualTo(Date.from(NOW));
		assertThat(o.getHours()).hasSize(24);

		HourOutlook first = o.getHours().get(0);
		assertThat(first.getTime()).isEqualTo(Date.from(T0));
		assertThat(first.getTemperature()).as("10487 at 06:00, not O457").isEqualTo(6.0);
		assertThat(first.getDewPoint()).isEqualTo(2.0);
		assertThat(first.getWindSpeed()).isEqualTo(3.0);
		assertThat(first.getWindDirection()).isEqualTo(270.0);
		// period values: the ones ending 07:00
		assertThat(first.getPrecipitation()).isCloseTo(0.7, within(1e-9));
		assertThat(first.getPrecipitationProbability()).isEqualTo(70.0);
		assertThat(first.getWindGust()).isEqualTo(7.0);
		assertThat(first.getWeatherCode()).isEqualTo(61);
		// ICON-D2 covers 06:00..11:00: cloud from ICON (1000 + hour), radiation = direct + diffuse ending 07:00
		assertThat(first.getCloudCover()).isEqualTo(1006.0);
		assertThat(first.getGlobalRadiation()).isEqualTo(70.0 + 7.0);
		assertThat(first.getDirectRadiation()).isEqualTo(70.0);
		assertThat(first.getDiffuseRadiation()).isEqualTo(7.0);
		assertThat(first.getSunAzimuth()).isEqualTo(96.0);
		assertThat(first.getSunElevation()).isEqualTo(6.0);
		assertThat(first.isDaylight()).as("06:30 UTC is after sunrise 05:15").isTrue();

		HourOutlook noon = o.getHours().get(6); // 12:00 UTC: ICON no longer covers it
		assertThat(noon.getCloudCover()).as("MOSMIX N where ICON-D2 ends").isEqualTo(12.0);
		assertThat(noon.getGlobalRadiation()).as("MOSMIX Rad1h ending 13:00").isEqualTo(130.0);
		assertThat(noon.isSetDirectRadiation()).as("MOSMIX does not split").isFalse();
		assertThat(noon.isSetDiffuseRadiation()).isFalse();

		HourOutlook night = o.getHours().get(14); // 20:00 UTC
		assertThat(night.isDaylight()).isFalse();
		assertThat(night.isSetCloudCover()).isTrue();

		HourOutlook last = o.getHours().get(23);
		assertThat(last.getTime()).isEqualTo(Date.from(T0.plus(H.multipliedBy(23))));
	}

	@Test
	void daysSummariseTheLocalCalendarDaysFromTomorrow() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getDays()).extracting(DayOutlook::getDate).containsExactly("2026-10-05", "2026-10-06");
		DayOutlook tomorrow = o.getDays().get(0);
		// local 5 Oct = 4 Oct 22:00 UTC .. 5 Oct 22:00 UTC; temperature = hour of day UTC, so min 0, max 23
		assertThat(tomorrow.getTemperatureMin()).isEqualTo(0.0);
		assertThat(tomorrow.getTemperatureMax()).isEqualTo(23.0);
		// precipitation 0.1 * hour, periods ending 23:00 (4th) .. 22:00 (5th)
		double expected = 0.1 * (23 + 0) + 0.1 * (1 + 2 + 3 + 4 + 5 + 6 + 7 + 8 + 9 + 10 + 11 + 12 + 13 + 14 + 15 + 16 + 17 + 18 + 19 + 20 + 21 + 22);
		assertThat(tomorrow.getPrecipitation()).isCloseTo(expected, within(1e-9));
		assertThat(tomorrow.getPrecipitationProbability()).isEqualTo(230.0);
		assertThat(tomorrow.getSunshineHours()).isCloseTo(24 * 600 / 3600.0, within(1e-9));
		// Rad1h = 10 × UTC hour, periods ending 23:00 (4th) .. 22:00 (5th): 230 + 10 × (1 + … + 22) Wh/m²
		assertThat(tomorrow.getInsolation()).isCloseTo((230 + 10 * (22 * 23 / 2)) / 1000.0, within(1e-9));
		assertThat(tomorrow.getWindGustMax()).isEqualTo(23.0);
		assertThat(tomorrow.getWeatherCode()).as("rain 61 is more significant than fog 45 or clouds 3").isEqualTo(61);
		assertThat(tomorrow.getUvIndexMax()).isEqualTo(2.7);
		assertThat(tomorrow.getSunrise()).isEqualTo(Date.from(Instant.parse("2026-10-05T05:17:00Z")));
		assertThat(tomorrow.getSunset()).isEqualTo(Date.from(Instant.parse("2026-10-05T16:43:00Z")));
		assertThat(tomorrow.getDaylightHours()).isCloseTo(11.0 + 26.0 / 60, within(1e-9));
		assertThat(o.getDays().get(1).getUvIndexMax()).isEqualTo(2.8);
		assertThat(tomorrow.getSolarNoon()).isEqualTo(Date.from(Instant.parse("2026-10-05T11:00:00Z")));
	}

	@Test
	void todayCarriesSunEventsAndUv() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		DayOutlook today = o.getToday();
		assertThat(today).isNotNull();
		assertThat(today.getDate()).isEqualTo("2026-10-04");
		assertThat(today.getSunrise()).isEqualTo(Date.from(Instant.parse("2026-10-04T05:15:00Z")));
		assertThat(today.getSunset()).isEqualTo(Date.from(Instant.parse("2026-10-04T16:45:00Z")));
		assertThat(today.getSolarNoon()).isEqualTo(Date.from(Instant.parse("2026-10-04T11:00:00Z")));
		assertThat(today.getUvIndexMax()).as("the UV value ending 5 Oct 00:00 UTC").isEqualTo(2.0);
		assertThat(today.getTemperatureMax()).isEqualTo(21.0);
	}

	@Test
	void sourcesNameWhatWasUsed() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getSources()).extracting(n -> n.getProductId()).containsExactly("MOSMIX_L", "ICON-D2", "UVI", "solar");
		assertThat(o.getSources().get(0).getLocation()).isEqualTo("Station 10487");
		assertThat(o.getSources().get(0).getDistanceMeters()).isEqualTo(466.0);
		assertThat(o.getSources().get(0).getQuantities()).contains("Bewölkung/Strahlung wo ICON-D2 fehlt");
		assertThat(o.getSources().get(1).getQuantities()).isEqualTo("Bewölkung, Strahlung direkt und diffus");
		assertThat(o.getSources().get(1).getLocation()).isEqualTo("Zelle 884,393 (icon-d2-regular-lat-lon)");
		assertThat(o.getSources().get(1).getIssuedAt()).isEqualTo(Date.from(Instant.parse("2026-10-04T00:00:00Z")));
	}

	@Test
	void withoutReportOnlyTheHead() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.empty(), BERLIN, NOW);
		assertThat(o.getSiteId()).isEqualTo("home");
		assertThat(o.getHours()).isEmpty();
		assertThat(o.getDays()).isEmpty();
		assertThat(o.getSources()).isEmpty();
		assertThat(o.getToday()).isNull();
	}

	@Test
	void significanceOrdersWeather() {
		assertThat(OutlookBuilder.significance(95)).isGreaterThan(OutlookBuilder.significance(71));
		assertThat(OutlookBuilder.significance(71)).isGreaterThan(OutlookBuilder.significance(61));
		assertThat(OutlookBuilder.significance(86)).as("snow shower").isGreaterThan(OutlookBuilder.significance(81));
		assertThat(OutlookBuilder.significance(61)).isGreaterThan(OutlookBuilder.significance(53));
		assertThat(OutlookBuilder.significance(53)).isGreaterThan(OutlookBuilder.significance(45));
		assertThat(OutlookBuilder.significance(45)).isGreaterThan(OutlookBuilder.significance(3));
	}

	// --- fixtures ----------------------------------------------------------------------------

	@Test
	void anOwnStationGivesTheObservationBesideTheForecastAndANote() {
		SourceDataset ws90 = dataset("ecowitt", "WS90", Instant.parse("2026-10-04T06:39:00Z"));
		ws90.setOrigin(Origin.LOCAL_STATION);
		ws90.setStationId("75459");
		ws90.setDistanceMeters(0);
		Instant older = Instant.parse("2026-10-04T06:38:00Z");
		Instant newest = Instant.parse("2026-10-04T06:39:00Z");
		add(ws90, MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, older, 7.9);
		add(ws90, MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, newest, 8.2);
		add(ws90, MeasurementKind.RELATIVE_HUMIDITY, Level.GROUND_2M, Statistic.INSTANT, null, newest, 81.0);
		add(ws90, MeasurementKind.WIND_SPEED, Level.UNSPECIFIED, Statistic.INSTANT, null, newest, 1.4);
		add(ws90, MeasurementKind.WIND_GUST, Level.UNSPECIFIED, Statistic.MAX, Duration.ofMinutes(1), newest, 3.1);
		add(ws90, MeasurementKind.WIND_DIRECTION, Level.UNSPECIFIED, Statistic.INSTANT, null, older, 60.0);
		add(ws90, MeasurementKind.GLOBAL_RADIATION, Level.SURFACE, Statistic.INSTANT, null, newest, 126.1);
		add(ws90, MeasurementKind.UV_INDEX, Level.SURFACE, Statistic.INSTANT, null, newest, 1.0);
		add(ws90, MeasurementKind.PRECIPITATION, Level.SURFACE, Statistic.ACCUMULATED, null, newest, 12.5);
		add(ws90, MeasurementKind.CAPACITOR_VOLTAGE, Level.UNSPECIFIED, Statistic.INSTANT, null, newest, 0.7);
		report.getDatasets().add(0, ws90);

		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);

		Observation obs = o.getObservation();
		assertThat(obs).isNotNull();
		assertThat(obs.getProviderId()).isEqualTo("ecowitt");
		assertThat(obs.getProductId()).isEqualTo("WS90");
		assertThat(obs.getStationId()).isEqualTo("75459");
		assertThat(obs.getTime()).isEqualTo(Date.from(newest));
		assertThat(obs.getTemperature()).as("the newest, not the older").isEqualTo(8.2);
		assertThat(obs.getHumidity()).isEqualTo(81.0);
		assertThat(obs.getWindSpeed()).isEqualTo(1.4);
		assertThat(obs.getWindGust()).isEqualTo(3.1);
		assertThat(obs.getWindDirection()).as("the only direction, older").isEqualTo(60.0);
		assertThat(obs.getGlobalRadiation()).isEqualTo(126.1);
		assertThat(obs.getUvIndex()).isEqualTo(1.0);
		assertThat(obs.getRainTotal()).isEqualTo(12.5);
		assertThat(obs.getCapacitorVoltage()).isEqualTo(0.7);
		assertThat(obs.isSetBatteryLevel()).isFalse();
		// the forecast is untouched: the hour still comes from MOSMIX
		assertThat(o.getHours().get(0).getTemperature()).isEqualTo(6.0);
		assertThat(o.getSources()).extracting(n -> n.getProductId()).containsExactly("MOSMIX_L", "ICON-D2", "UVI", "solar", "WS90");
		assertThat(o.getSources().get(4).getProviderId()).isEqualTo("ecowitt");
		assertThat(o.getSources().get(4).getLocation()).isEqualTo("Station 75459");
		assertThat(o.getSources().get(4).getQuantities()).startsWith("gemessen jetzt");
	}

	@Test
	void theLookBackStartsEarlierAndCarriesTheStationInTenMinuteSlots() {
		SourceDataset ws90 = dataset("ecowitt", "WS90", NOW);
		ws90.setOrigin(Origin.LOCAL_STATION);
		ws90.setStationId("75459");
		// one value a minute from 04:00 to now; temperature = minutes since 04:00 / 10, so slot means are easy
		Instant from = Instant.parse("2026-10-04T04:00:00Z");
		for (int m = 0; from.plusSeconds(m * 60L).isBefore(NOW); m++) {
			Instant at = from.plusSeconds(m * 60L);
			add(ws90, MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, at, m / 10.0);
			add(ws90, MeasurementKind.WIND_GUST, Level.UNSPECIFIED, Statistic.MAX, Duration.ofMinutes(1), at, m % 10);
			add(ws90, MeasurementKind.GLOBAL_RADIATION, Level.SURFACE, Statistic.INSTANT, null, at, 100.0);
		}
		// and one before the look-back, which must not appear
		add(ws90, MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, Instant.parse("2026-10-04T03:30:00Z"), -99);
		report.getDatasets().add(ws90);

		Outlook o = new OutlookBuilder(24, 2, 2).build(site, Optional.of(report), BERLIN, NOW);

		assertThat(o.getHours()).hasSize(26);
		assertThat(o.getHours().get(0).getTime()).isEqualTo(Date.from(Instant.parse("2026-10-04T04:00:00Z")));
		assertThat(o.getHours().get(2).getTime()).as("the current hour is third").isEqualTo(Date.from(T0));
		assertThat(o.getHours().get(0).getTemperature()).as("what MOSMIX said for 04:00").isEqualTo(4.0);
		// 04:00 .. 06:40 = 16 slots of ten minutes
		assertThat(o.getMeasured()).hasSize(16);
		MeasuredPoint first = o.getMeasured().get(0);
		assertThat(first.getTime()).isEqualTo(Date.from(Instant.parse("2026-10-04T04:05:00Z")));
		assertThat(first.getTemperature()).as("mean of 0.0 .. 0.9").isCloseTo(0.45, within(1e-9));
		assertThat(first.getWindGust()).as("the slot's maximum").isEqualTo(9.0);
		assertThat(first.getGlobalRadiation()).isEqualTo(100.0);
		assertThat(first.isSetHumidity()).isFalse();
		MeasuredPoint last = o.getMeasured().get(15);
		assertThat(last.getTime()).isEqualTo(Date.from(Instant.parse("2026-10-04T06:35:00Z")));
		assertThat(last.getTemperature()).as("06:30 .. 06:39 = minutes 150..159").isCloseTo(15.45, within(1e-9));
		assertThat(o.getObservation().getTemperature()).isEqualTo(15.9);
	}

	@Test
	void withoutALookBackNothingIsMeasured() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getHours().get(0).getTime()).isEqualTo(Date.from(T0));
		assertThat(o.getMeasured()).isEmpty();
	}

	@Test
	void withoutAnOwnStationThereIsNoObservation() {
		Outlook o = new OutlookBuilder(24, 2).build(site, Optional.of(report), BERLIN, NOW);
		assertThat(o.getObservation()).isNull();
	}

	private static StationBinding stationBinding(String id, int rank) {
		StationBinding b = F.createStationBinding();
		b.setProviderId("dwd");
		b.setProductId("MOSMIX_L");
		b.setRank(rank);
		Station s = F.createStation();
		s.setId(id);
		b.setStation(s);
		return b;
	}

	/** 48 h from 4 Oct 00:00 UTC; every value encodes the UTC hour (plus an offset for the other station) */
	private static SourceDataset mosmix(String station, int offset) {
		SourceDataset ds = dataset("dwd", "MOSMIX_L", Instant.parse("2026-10-04T03:00:00Z"));
		ds.setStationId(station);
		ds.setDistanceMeters("10487".equals(station) ? 466 : 4149);
		Instant start = Instant.parse("2026-10-04T00:00:00Z");
		for (int i = 0; i <= 72; i++) {
			Instant t = start.plus(H.multipliedBy(i));
			int hour = (i % 24);
			add(ds, MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, t, hour + offset);
			add(ds, MeasurementKind.DEW_POINT, Level.GROUND_2M, Statistic.INSTANT, null, t, 2 + offset);
			add(ds, MeasurementKind.WIND_SPEED, Level.GROUND_10M, Statistic.INSTANT, null, t, 3 + offset);
			add(ds, MeasurementKind.WIND_DIRECTION, Level.GROUND_10M, Statistic.INSTANT, null, t, 270 + offset);
			add(ds, MeasurementKind.CLOUD_COVER, Level.CLOUD_TOTAL, Statistic.INSTANT, null, t, hour + offset);
			add(ds, MeasurementKind.PRECIPITATION, Level.SURFACE, Statistic.ACCUMULATED, H, t, 0.1 * hour + offset);
			MeasuredValue p = add(ds, MeasurementKind.PRECIPITATION, Level.SURFACE, Statistic.PROBABILITY, H, t, 10 * hour + offset);
			p.setThreshold(0.1);
			MeasuredValue p5 = add(ds, MeasurementKind.PRECIPITATION, Level.SURFACE, Statistic.PROBABILITY, H, t, 999);
			p5.setThreshold(5.0);
			add(ds, MeasurementKind.WIND_GUST, Level.GROUND_10M, Statistic.MAX, H, t, hour + offset);
			add(ds, MeasurementKind.GLOBAL_RADIATION, Level.SURFACE, Statistic.MEAN, H, t, 10 * hour + offset);
			add(ds, MeasurementKind.SUNSHINE_DURATION, Level.SURFACE, Statistic.ACCUMULATED, H, t, 600 + offset);
			MeasuredValue ww = F.createMeasuredValue();
			ww.setKind(MeasurementKind.SIGNIFICANT_WEATHER);
			ww.setLevel(Level.UNSPECIFIED);
			ww.setStatistic(Statistic.INSTANT);
			ww.setValidAt(t);
			ww.setCode(hour == 7 ? 61 : hour == 3 ? 45 : 3);
			ds.getValues().add(ww);
		}
		return ds;
	}

	private static SourceDataset icon(int hours) {
		SourceDataset ds = dataset("dwd", "ICON-D2", Instant.parse("2026-10-04T00:00:00Z"));
		GridCell cell = F.createGridCell();
		cell.setGridId("icon-d2-regular-lat-lon");
		cell.setI(884);
		cell.setJ(393);
		ds.setCell(cell);
		ds.setDistanceMeters(1112);
		for (int i = 0; i < hours; i++) {
			Instant t = T0.plus(H.multipliedBy(i));
			add(ds, MeasurementKind.CLOUD_COVER, Level.CLOUD_TOTAL, Statistic.INSTANT, null, t, 1000 + 6 + i);
			add(ds, MeasurementKind.DIRECT_RADIATION, Level.SURFACE, Statistic.MEAN, H, t.plus(H), 10.0 * (7 + i));
			add(ds, MeasurementKind.DIFFUSE_RADIATION, Level.SURFACE, Statistic.MEAN, H, t.plus(H), 7 + i);
		}
		return ds;
	}

	private static SourceDataset uv() {
		SourceDataset ds = dataset("dwd", "UVI", Instant.parse("2026-10-04T04:27:38Z"));
		add(ds, MeasurementKind.UV_INDEX, Level.SURFACE, Statistic.MAX, Duration.ofDays(1), Instant.parse("2026-10-05T00:00:00Z"), 2.0);
		add(ds, MeasurementKind.UV_INDEX, Level.SURFACE, Statistic.MAX, Duration.ofDays(1), Instant.parse("2026-10-06T00:00:00Z"), 2.7);
		add(ds, MeasurementKind.UV_INDEX, Level.SURFACE, Statistic.MAX, Duration.ofDays(1), Instant.parse("2026-10-07T00:00:00Z"), 2.8);
		return ds;
	}

	private static SourceDataset solar() {
		SourceDataset ds = dataset(WeatherConstants.COMPUTED_PROVIDER_ID, WeatherConstants.SOLAR_PRODUCT_ID, NOW);
		for (int i = 0; i < 48; i++) {
			Instant t = Instant.parse("2026-10-04T00:00:00Z").plus(H.multipliedBy(i));
			add(ds, MeasurementKind.SUN_ELEVATION, Level.UNSPECIFIED, Statistic.INSTANT, null, t, i % 24);
			add(ds, MeasurementKind.SUN_AZIMUTH, Level.UNSPECIFIED, Statistic.INSTANT, null, t, 90 + i % 24);
		}
		return ds;
	}

	private static DayInfo day(LocalDate date, String sunrise, String sunset) {
		DayInfo d = F.createDayInfo();
		d.setDate(date);
		d.setSunrise(Instant.parse(sunrise));
		d.setSunset(Instant.parse(sunset));
		d.setDayLength(Duration.between(Instant.parse(sunrise), Instant.parse(sunset)));
		d.setSolarNoon(date.atTime(11, 0).toInstant(ZoneOffset.UTC));
		return d;
	}

	private static SourceDataset dataset(String provider, String product, Instant issued) {
		SourceDataset ds = F.createSourceDataset();
		ds.setProviderId(provider);
		ds.setProductId(product);
		ds.setIssuedAt(issued);
		return ds;
	}

	private static MeasuredValue add(SourceDataset ds, MeasurementKind kind, Level level, Statistic statistic, Duration period,
			Instant at, double value) {
		MeasuredValue v = F.createMeasuredValue();
		v.setKind(kind);
		v.setLevel(level);
		v.setStatistic(statistic);
		if (period != null) {
			v.setPeriod(period);
		}
		v.setValidAt(at);
		v.setValue(value);
		ds.getValues().add(v);
		return v;
	}
}
