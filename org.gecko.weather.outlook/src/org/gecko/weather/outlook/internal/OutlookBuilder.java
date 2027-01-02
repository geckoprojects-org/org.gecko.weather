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

import static java.util.Objects.requireNonNull;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Predicate;

import org.gecko.weather.api.SiteStations;
import org.gecko.weather.api.WeatherConstants;
import org.gecko.weather.model.weather.DayInfo;
import org.gecko.weather.model.weather.Level;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.MeasurementKind;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.Statistic;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.outlook.model.outlook.DayOutlook;
import org.gecko.weather.outlook.model.outlook.ForecastPoint;
import org.gecko.weather.outlook.model.outlook.ForecastStation;
import org.gecko.weather.outlook.model.outlook.HourOutlook;
import org.gecko.weather.outlook.model.outlook.MeasuredPoint;
import org.gecko.weather.outlook.model.outlook.Observation;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.SourceNote;

/**
 * Builds an {@link Outlook} from a site's report: the hours, today and the days after it. The report keeps every source apart (ADR-0013);
 * a weather page needs one number per quantity and hour, so this consumer picks — by a fixed rule,
 * and the outlook names the datasets it picked from:
 * <ul>
 * <li>temperature, dew point, wind, gusts, precipitation and its probability, weather code,
 * sunshine: MOSMIX_L of the site's rank-0 station (the nearest unless assigned by hand);</li>
 * <li>cloud cover and global radiation: the ICON-D2 cell where it covers the hour (2.2 km beats a
 * station kilometres away), MOSMIX otherwise — radiation from ICON-D2 is direct + diffuse;</li>
 * <li>UV index: the daily maximum of the UV product;</li>
 * <li>sun elevation, sunrise, sunset: the computed solar dataset and day events.</li>
 * </ul>
 * Instant quantities are read at the hour's start, period quantities from the value that ends one
 * hour later — the hour from 14:00 shows the rain that falls until 15:00.
 * <p>
 * Further stations the site's owner has added stand beside that in {@code stations}, each on its own.
 * <p>
 * With {@code pastHours} the hours start before the current one: a look-back in which the own
 * station's measurements ({@code measured}, ten-minute slots) stand beside what the sources had
 * forecast for those hours. The forecast is not replaced by the measurement there either. Without
 * measurements two hours are enough: now is then not at the very edge, where it is hard to see.
 *
 * @author Mark Hoffmann
 * @since 04.10.2026
 */
public final class OutlookBuilder {

	static final String DWD = "dwd";
	static final String MOSMIX = "MOSMIX_L";
	static final String ICON = "ICON-D2";
	static final String UV = "UVI";
	static final Duration HOUR = Duration.ofHours(1);
	/** Sun below this is night — the upper limb at the horizon with refraction. */
	static final double HORIZON_DEGREES = -0.833;

	/** Width of one slot of the measured look-back. */
	static final Duration SLOT = Duration.ofMinutes(10);
	/** Hours before the current one where nothing was measured. */
	static final int UNMEASURED_PAST_HOURS = 2;

	private final int hours;
	private final int days;
	private final int pastHours;

	public OutlookBuilder(int hours, int days) {
		this(hours, days, 0);
	}

	/**
	 * @param hours     hours from the current full hour on
	 * @param days      days from tomorrow on
	 * @param pastHours hours before the current full hour the outlook starts with — the look-back in
	 *                  which the own station's measurements stand beside what was forecast
	 */
	public OutlookBuilder(int hours, int days, int pastHours) {
		if (hours < 1 || days < 0 || pastHours < 0) {
			throw new IllegalArgumentException("hours must be positive, days and pastHours not negative");
		}
		this.hours = hours;
		this.days = days;
		this.pastHours = pastHours;
	}

	public Outlook build(Site site, Optional<WeatherReport> report, ZoneId zone, Instant now) {
		requireNonNull(site, "site");
		requireNonNull(report, "report");
		requireNonNull(zone, "zone");
		requireNonNull(now, "now");
		OutlookFactory f = OutlookFactory.eINSTANCE;
		Outlook outlook = f.createOutlook();
		outlook.setSiteId(site.getId());
		outlook.setSiteName(site.getName());
		if (site.getPosition() != null) {
			outlook.setLatitude(site.getPosition().getLatitude());
			outlook.setLongitude(site.getPosition().getLongitude());
		}
		outlook.setTimeZone(zone.getId());
		outlook.setGeneratedAt(Date.from(now));
		if (report.isEmpty()) {
			return outlook;
		}
		Sources s = new Sources(site, report.get());
		s.fetchedAt().map(Date::from).ifPresent(outlook::setFetchedAt);
		Instant current = now.truncatedTo(ChronoUnit.HOURS);
		outlook.getMeasured().addAll(s.measured(current.minus(HOUR.multipliedBy(pastHours)), now));
		int past = outlook.getMeasured().isEmpty() ? s.forecastBefore(current, Math.min(pastHours, UNMEASURED_PAST_HOURS)) : pastHours;
		Instant start = current.minus(HOUR.multipliedBy(past));
		// the sun alone is computed for any place; hours and days made of it would look like a dry and mild forecast
		boolean forecast = s.hasForecast();
		for (int h = 0; (forecast || s.hasCompared()) && h < past + hours; h++) {
			outlook.getHours().add(hour(s, start.plus(HOUR.multipliedBy(h)), report.get()));
		}
		LocalDate today = LocalDate.ofInstant(now, zone);
		outlook.setToday(day(s, today, zone, report.get()));
		for (int d = 1; forecast && d <= days; d++) {
			outlook.getDays().add(day(s, today.plusDays(d), zone, report.get()));
		}
		outlook.getStations().addAll(s.stations(outlook.getHours()));
		s.observation().ifPresent(outlook::setObservation);
		s.notes(outlook);
		return outlook;
	}

	// --- hours -------------------------------------------------------------------------------

	private HourOutlook hour(Sources s, Instant t, WeatherReport report) {
		HourOutlook h = OutlookFactory.eINSTANCE.createHourOutlook();
		h.setTime(Date.from(t));
		Instant end = t.plus(HOUR);
		s.mosmix(MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, t).ifPresent(h::setTemperature);
		s.mosmix(MeasurementKind.DEW_POINT, Level.GROUND_2M, Statistic.INSTANT, null, t).ifPresent(h::setDewPoint);
		s.cloudCover(t).ifPresent(h::setCloudCover);
		s.mosmix(MeasurementKind.PRECIPITATION, Level.SURFACE, Statistic.ACCUMULATED, HOUR, end).ifPresent(h::setPrecipitation);
		s.precipitationProbability(end).ifPresent(h::setPrecipitationProbability);
		s.mosmix(MeasurementKind.WIND_SPEED, Level.GROUND_10M, Statistic.INSTANT, null, t).ifPresent(h::setWindSpeed);
		s.mosmix(MeasurementKind.WIND_DIRECTION, Level.GROUND_10M, Statistic.INSTANT, null, t).ifPresent(h::setWindDirection);
		s.mosmix(MeasurementKind.WIND_GUST, Level.GROUND_10M, Statistic.MAX, HOUR, end).ifPresent(h::setWindGust);
		s.globalRadiation(end).ifPresent(h::setGlobalRadiation);
		s.icon(MeasurementKind.DIRECT_RADIATION, end).ifPresent(h::setDirectRadiation);
		s.icon(MeasurementKind.DIFFUSE_RADIATION, end).ifPresent(h::setDiffuseRadiation);
		s.weatherCode(end).ifPresent(h::setWeatherCode);
		s.sunAzimuth(t).ifPresent(h::setSunAzimuth);
		OptionalDouble elevation = s.sunElevation(t);
		elevation.ifPresent(h::setSunElevation);
		h.setDaylight(daylight(report, t.plus(Duration.ofMinutes(30)), elevation));
		return h;
	}

	/** Between sunrise and sunset of a day event, or — without one — the sun above the horizon. */
	static boolean daylight(WeatherReport report, Instant mid, OptionalDouble elevation) {
		for (DayInfo d : report.getDays()) {
			if (d.getSunrise() != null && d.getSunset() != null && !mid.isBefore(d.getSunrise()) && mid.isBefore(d.getSunset())) {
				return true;
			}
		}
		boolean polarOrUnknown = report.getDays().stream().noneMatch(d -> d.getSunrise() != null);
		return polarOrUnknown && elevation.isPresent() && elevation.getAsDouble() > HORIZON_DEGREES;
	}

	// --- days --------------------------------------------------------------------------------

	private DayOutlook day(Sources s, LocalDate date, ZoneId zone, WeatherReport report) {
		DayOutlook d = OutlookFactory.eINSTANCE.createDayOutlook();
		d.setDate(date.toString());
		Instant from = date.atStartOfDay(zone).toInstant();
		Instant to = date.plusDays(1).atStartOfDay(zone).toInstant();
		Predicate<Instant> instantIn = t -> !t.isBefore(from) && t.isBefore(to);
		Predicate<Instant> periodEndIn = t -> t.isAfter(from) && !t.isAfter(to);

		List<Double> temps = s.mosmixSeries(MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, instantIn);
		temps.stream().min(Comparator.naturalOrder()).ifPresent(d::setTemperatureMin);
		temps.stream().max(Comparator.naturalOrder()).ifPresent(d::setTemperatureMax);
		List<Double> rain = s.mosmixSeries(MeasurementKind.PRECIPITATION, Level.SURFACE, Statistic.ACCUMULATED, HOUR, periodEndIn);
		if (!rain.isEmpty()) {
			d.setPrecipitation(rain.stream().mapToDouble(Double::doubleValue).sum());
		}
		s.mosmixValues(v -> v.getKind() == MeasurementKind.PRECIPITATION && v.getStatistic() == Statistic.PROBABILITY
				&& HOUR.equals(v.getPeriod()) && v.isSetThreshold() && Math.abs(v.getThreshold() - 0.1) < 1e-9
				&& periodEndIn.test(v.getValidAt())).stream().max(Comparator.naturalOrder()).ifPresent(d::setPrecipitationProbability);
		List<Double> sun = s.mosmixSeries(MeasurementKind.SUNSHINE_DURATION, Level.SURFACE, Statistic.ACCUMULATED, HOUR, periodEndIn);
		if (!sun.isEmpty()) {
			d.setSunshineHours(sun.stream().mapToDouble(Double::doubleValue).sum() / 3600.0);
		}
		// Wh/m² per hour = mean W/m² over the hour; summed and divided by 1000 → kWh/m²
		List<Double> radiation = new ArrayList<>();
		for (Instant t = from; t.isBefore(to); t = t.plus(HOUR)) {
			s.globalRadiation(t.plus(HOUR)).ifPresent(radiation::add);
		}
		if (!radiation.isEmpty()) {
			d.setInsolation(radiation.stream().mapToDouble(Double::doubleValue).sum() / 1000.0);
		}
		List<Double> clouds = new ArrayList<>();
		for (Instant t = from; t.isBefore(to); t = t.plus(HOUR)) {
			s.cloudCover(t).ifPresent(clouds::add);
		}
		if (!clouds.isEmpty()) {
			d.setCloudCoverMean(clouds.stream().mapToDouble(Double::doubleValue).average().orElseThrow());
		}
		s.mosmixSeries(MeasurementKind.WIND_GUST, Level.GROUND_10M, Statistic.MAX, HOUR, periodEndIn).stream()
				.max(Comparator.naturalOrder()).ifPresent(d::setWindGustMax);
		s.mosmixCodes(periodEndIn).stream().max(Comparator.comparingInt(OutlookBuilder::significance))
				.ifPresent(d::setWeatherCode);
		s.uvMax(date).ifPresent(d::setUvIndexMax);
		report.getDays().stream().filter(i -> date.equals(i.getDate())).findFirst().ifPresent(i -> {
			if (i.getSunrise() != null) {
				d.setSunrise(Date.from(i.getSunrise()));
			}
			if (i.getSunset() != null) {
				d.setSunset(Date.from(i.getSunset()));
			}
			if (i.getSolarNoon() != null) {
				d.setSolarNoon(Date.from(i.getSolarNoon()));
			}
			if (i.getDayLength() != null) {
				d.setDaylightHours(i.getDayLength().toSeconds() / 3600.0);
			}
		});
		return d;
	}

	/**
	 * How much a ww code says about the day: thunder over snow over rain over drizzle over fog over
	 * the cloud codes 0–3. The WMO numbers almost sort this way themselves; fog (45, 49) is lifted
	 * below precipitation, which the raw numbers would not do.
	 */
	static int significance(int ww) {
		if (ww >= 95) {
			return 600 + ww;
		}
		if (ww >= 70 && ww <= 79 || ww == 85 || ww == 86) {
			return 500 + ww;
		}
		if (ww >= 60 && ww <= 69 || ww >= 80 && ww <= 94) {
			return 400 + ww;
		}
		if (ww >= 50 && ww <= 59) {
			return 300 + ww;
		}
		if (ww == 45 || ww == 49) {
			return 200 + ww;
		}
		return ww;
	}

	// --- the datasets and the picking rule ---------------------------------------------------

	/** The datasets the rule reads, indexed by value identity and valid time. */
	static final class Sources {
		private final SourceDataset mosmix;
		private final SourceDataset icon;
		private final SourceDataset uv;
		private final SourceDataset solar;
		private final SourceDataset station;
		/** The DWD stations shown: first the site's own, then the added ones. */
		private final List<StationBinding> bound;
		private final List<SourceDataset> mosmixes;
		private final Map<String, MeasuredValue> mosmixIndex = new HashMap<>();
		private final Map<String, MeasuredValue> iconIndex = new HashMap<>();
		private final Map<String, MeasuredValue> solarIndex = new HashMap<>();
		private boolean iconUsed;
		private boolean mosmixCloudUsed;

		Sources(Site site, WeatherReport report) {
			this.bound = SiteStations.shown(site, DWD, MOSMIX);
			this.mosmixes = report.getDatasets().stream().filter(d -> DWD.equals(d.getProviderId()) && MOSMIX.equals(d.getProductId())).toList();
			this.mosmix = primaryStation().orElse(null);
			this.icon = first(report, DWD, ICON).orElse(null);
			this.uv = first(report, DWD, UV).orElse(null);
			this.solar = first(report, WeatherConstants.COMPUTED_PROVIDER_ID, WeatherConstants.SOLAR_PRODUCT_ID).orElse(null);
			this.station = ownStation(report).orElse(null);
			index(mosmix, mosmixIndex);
			index(icon, iconIndex);
			index(solar, solarIndex);
		}

		boolean hasForecast() {
			return mosmix != null || icon != null;
		}

		/** How many of the hours right before this one are forecast, at most {@code max}: a site just created has none. */
		int forecastBefore(Instant current, int max) {
			int n = 0;
			while (n < max && mosmix(MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, current.minus(HOUR.multipliedBy(n + 1L))).isPresent()) {
				n++;
			}
			return n;
		}

		/** When MOSMIX was fetched, on which every hour and day rests; ICON-D2 only without it. */
		Optional<Instant> fetchedAt() {
			return Optional.ofNullable(mosmix != null ? mosmix : icon).map(SourceDataset::getRetrievedAt);
		}

		/** MOSMIX of the site's station; while there is none, any other that no added station says. */
		private Optional<SourceDataset> primaryStation() {
			return bound.stream().findFirst().flatMap(this::of).or(() -> mosmixes.stream()
					.filter(d -> bound.stream().skip(1).noneMatch(b -> b.getStation().getId().equals(d.getStationId()))).findFirst());
		}

		private Optional<SourceDataset> of(StationBinding binding) {
			return mosmixes.stream().filter(d -> binding.getStation().getId().equals(d.getStationId())).findFirst();
		}

		boolean hasCompared() {
			return bound.stream().skip(1).anyMatch(b -> of(b).isPresent());
		}

		/** The stations as they are bound, also one without a forecast; the added ones with their values. */
		List<ForecastStation> stations(List<HourOutlook> hours) {
			List<ForecastStation> all = new ArrayList<>();
			if (mosmix != null && bound.stream().limit(1).noneMatch(b -> of(b).isPresent())) {
				all.add(describe(mosmix, null));
			} else if (!bound.isEmpty()) {
				all.add(describe(mosmix, bound.getFirst()));
			}
			bound.stream().skip(1).forEach(b -> {
				SourceDataset dataset = of(b).orElse(null);
				ForecastStation station = describe(dataset, b);
				station.setCompared(true);
				if (dataset != null) {
					Map<String, MeasuredValue> index = new HashMap<>();
					index(dataset, index);
					hours.forEach(h -> point(index, h.getTime().toInstant()).ifPresent(station.getPoints()::add));
				}
				all.add(station);
			});
			return all;
		}

		private static Optional<ForecastPoint> point(Map<String, MeasuredValue> index, Instant t) {
			ForecastPoint p = OutlookFactory.eINSTANCE.createForecastPoint();
			p.setTime(Date.from(t));
			number(index.get(key(MeasurementKind.AIR_TEMPERATURE, Level.GROUND_2M, Statistic.INSTANT, null, t))).ifPresent(p::setTemperature);
			number(index.get(key(MeasurementKind.GLOBAL_RADIATION, Level.SURFACE, Statistic.MEAN, HOUR, t.plus(HOUR)))).ifPresent(p::setGlobalRadiation);
			return p.isSetTemperature() || p.isSetGlobalRadiation() ? Optional.of(p) : Optional.empty();
		}

		/** One of the two may be {@code null}. */
		private static ForecastStation describe(SourceDataset dataset, StationBinding binding) {
			ForecastStation s = OutlookFactory.eINSTANCE.createForecastStation();
			s.setProviderId(DWD);
			s.setProductId(MOSMIX);
			if (binding != null) {
				s.setStationId(binding.getStation().getId());
				s.setName(binding.getStation().getName());
				s.setDistanceMeters(binding.getDistanceMeters());
			} else {
				s.setStationId(dataset.getStationId());
				if (dataset.isSetDistanceMeters()) {
					s.setDistanceMeters(dataset.getDistanceMeters());
				}
			}
			if (dataset != null && dataset.getIssuedAt() != null) {
				s.setIssuedAt(Date.from(dataset.getIssuedAt()));
			}
			if (dataset != null && dataset.getRetrievedAt() != null) {
				s.setFetchedAt(Date.from(dataset.getRetrievedAt()));
			}
			return s;
		}

		/** The own station's dataset: the newest one with {@code Origin.LOCAL_STATION}, if several are bound. */
		static Optional<SourceDataset> ownStation(WeatherReport report) {
			return report.getDatasets().stream().filter(d -> d.getOrigin() == Origin.LOCAL_STATION)
					.max(Comparator.comparing(d -> d.getIssuedAt() == null ? Instant.MIN : d.getIssuedAt()));
		}

		/** The newest value per quantity of the own station — measured, shown beside the forecast, never merged. */
		Optional<Observation> observation() {
			if (station == null) {
				return Optional.empty();
			}
			Observation o = OutlookFactory.eINSTANCE.createObservation();
			o.setProviderId(station.getProviderId());
			o.setProductId(station.getProductId());
			o.setStationId(station.getStationId());
			Instant[] newest = { null };
			java.util.function.BiConsumer<MeasurementKind, java.util.function.DoubleConsumer> take = (kind, set) -> station.getValues()
					.stream().filter(v -> v.getKind() == kind && v.isSetValue() && v.getValidAt() != null)
					.max(Comparator.comparing(MeasuredValue::getValidAt)).ifPresent(v -> {
						set.accept(v.getValue());
						if (newest[0] == null || v.getValidAt().isAfter(newest[0])) {
							newest[0] = v.getValidAt();
						}
					});
			take.accept(MeasurementKind.AIR_TEMPERATURE, o::setTemperature);
			take.accept(MeasurementKind.RELATIVE_HUMIDITY, o::setHumidity);
			take.accept(MeasurementKind.WIND_SPEED, o::setWindSpeed);
			take.accept(MeasurementKind.WIND_GUST, o::setWindGust);
			take.accept(MeasurementKind.WIND_DIRECTION, o::setWindDirection);
			take.accept(MeasurementKind.GLOBAL_RADIATION, o::setGlobalRadiation);
			take.accept(MeasurementKind.UV_INDEX, o::setUvIndex);
			take.accept(MeasurementKind.PRECIPITATION, o::setRainTotal);
			take.accept(MeasurementKind.BATTERY_LEVEL, o::setBatteryLevel);
			take.accept(MeasurementKind.CAPACITOR_VOLTAGE, o::setCapacitorVoltage);
			take.accept(MeasurementKind.SIGNAL_STRENGTH, o::setSignalStrength);
			if (newest[0] == null) {
				return Optional.empty();
			}
			o.setTime(Date.from(newest[0]));
			return Optional.of(o);
		}

		/** The own station's values between {@code from} and {@code to} in ten-minute slots: means, the gust its maximum. */
		List<MeasuredPoint> measured(Instant from, Instant to) {
			if (station == null || !to.isAfter(from)) {
				return List.of();
			}
			Map<Instant, MeasuredPoint> slots = new java.util.TreeMap<>();
			Map<Instant, Map<MeasurementKind, double[]>> sums = new HashMap<>();
			for (MeasuredValue v : station.getValues()) {
				Instant at = v.getValidAt();
				if (at == null || !v.isSetValue() || at.isBefore(from) || !at.isBefore(to)) {
					continue;
				}
				long slotMillis = SLOT.toMillis();
				Instant slot = Instant.ofEpochMilli(Math.floorDiv(at.toEpochMilli(), slotMillis) * slotMillis);
				double[] acc = sums.computeIfAbsent(slot, k -> new HashMap<>()).computeIfAbsent(v.getKind(), k -> new double[] { 0, 0, Double.NEGATIVE_INFINITY });
				acc[0] += v.getValue();
				acc[1]++;
				acc[2] = Math.max(acc[2], v.getValue());
				slots.computeIfAbsent(slot, k -> {
					MeasuredPoint p = OutlookFactory.eINSTANCE.createMeasuredPoint();
					p.setTime(Date.from(k.plus(SLOT.dividedBy(2))));
					return p;
				});
			}
			for (Map.Entry<Instant, MeasuredPoint> e : slots.entrySet()) {
				Map<MeasurementKind, double[]> acc = sums.get(e.getKey());
				MeasuredPoint p = e.getValue();
				mean(acc, MeasurementKind.AIR_TEMPERATURE).ifPresent(p::setTemperature);
				mean(acc, MeasurementKind.RELATIVE_HUMIDITY).ifPresent(p::setHumidity);
				mean(acc, MeasurementKind.WIND_SPEED).ifPresent(p::setWindSpeed);
				mean(acc, MeasurementKind.WIND_DIRECTION).ifPresent(p::setWindDirection);
				mean(acc, MeasurementKind.GLOBAL_RADIATION).ifPresent(p::setGlobalRadiation);
				double[] gust = acc.get(MeasurementKind.WIND_GUST);
				if (gust != null) {
					p.setWindGust(gust[2]);
				}
			}
			return List.copyOf(slots.values());
		}

		private static Optional<Double> mean(Map<MeasurementKind, double[]> acc, MeasurementKind kind) {
			double[] a = acc.get(kind);
			return a == null || a[1] == 0 ? Optional.empty() : Optional.of(a[0] / a[1]);
		}

		static Optional<SourceDataset> first(WeatherReport report, String provider, String product) {
			return report.getDatasets().stream().filter(d -> provider.equals(d.getProviderId()) && product.equals(d.getProductId()))
					.findFirst();
		}

		private static void index(SourceDataset ds, Map<String, MeasuredValue> into) {
			if (ds == null) {
				return;
			}
			for (MeasuredValue v : ds.getValues()) {
				into.putIfAbsent(key(v.getKind(), v.getLevel(), v.getStatistic(), v.getPeriod(), v.getValidAt()), v);
			}
		}

		private static String key(MeasurementKind kind, Level level, Statistic statistic, Duration period, Instant at) {
			return kind + "|" + level + "|" + statistic + "|" + period + "|" + at;
		}

		private static Optional<Double> number(MeasuredValue v) {
			return v != null && v.isSetValue() ? Optional.of(v.getValue()) : Optional.empty();
		}

		Optional<Double> mosmix(MeasurementKind kind, Level level, Statistic statistic, Duration period, Instant at) {
			return number(mosmixIndex.get(key(kind, level, statistic, period, at)));
		}

		Optional<Double> cloudCover(Instant at) {
			Optional<Double> fromIcon = number(iconIndex.get(key(MeasurementKind.CLOUD_COVER, Level.CLOUD_TOTAL, Statistic.INSTANT, null, at)));
			if (fromIcon.isPresent()) {
				iconUsed = true;
				return fromIcon;
			}
			Optional<Double> fromMosmix = mosmix(MeasurementKind.CLOUD_COVER, Level.CLOUD_TOTAL, Statistic.INSTANT, null, at);
			fromMosmix.ifPresent(v -> mosmixCloudUsed = true);
			return fromMosmix;
		}

		Optional<Double> globalRadiation(Instant end) {
			Optional<Double> direct = number(iconIndex.get(key(MeasurementKind.DIRECT_RADIATION, Level.SURFACE, Statistic.MEAN, HOUR, end)));
			Optional<Double> diffuse = number(iconIndex.get(key(MeasurementKind.DIFFUSE_RADIATION, Level.SURFACE, Statistic.MEAN, HOUR, end)));
			if (direct.isPresent() && diffuse.isPresent()) {
				iconUsed = true;
				return Optional.of(direct.get() + diffuse.get());
			}
			Optional<Double> fromMosmix = mosmix(MeasurementKind.GLOBAL_RADIATION, Level.SURFACE, Statistic.MEAN, HOUR, end);
			fromMosmix.ifPresent(v -> mosmixCloudUsed = true);
			return fromMosmix;
		}

		/** A radiation component of ICON-D2, the hourly mean ending at {@code end}. */
		Optional<Double> icon(MeasurementKind kind, Instant end) {
			Optional<Double> v = number(iconIndex.get(key(kind, Level.SURFACE, Statistic.MEAN, HOUR, end)));
			v.ifPresent(x -> iconUsed = true);
			return v;
		}

		OptionalDouble sunAzimuth(Instant at) {
			MeasuredValue v = solarIndex.get(key(MeasurementKind.SUN_AZIMUTH, Level.UNSPECIFIED, Statistic.INSTANT, null, at));
			return v != null && v.isSetValue() ? OptionalDouble.of(v.getValue()) : OptionalDouble.empty();
		}

		Optional<Double> precipitationProbability(Instant end) {
			return mosmixValues(v -> v.getKind() == MeasurementKind.PRECIPITATION && v.getStatistic() == Statistic.PROBABILITY
					&& HOUR.equals(v.getPeriod()) && v.isSetThreshold() && Math.abs(v.getThreshold() - 0.1) < 1e-9
					&& end.equals(v.getValidAt())).stream().findFirst();
		}

		Optional<Integer> weatherCode(Instant end) {
			MeasuredValue v = mosmixIndex.get(key(MeasurementKind.SIGNIFICANT_WEATHER, Level.UNSPECIFIED, Statistic.INSTANT, null, end));
			return v != null && v.isSetCode() ? Optional.of(v.getCode()) : Optional.empty();
		}

		OptionalDouble sunElevation(Instant at) {
			MeasuredValue v = solarIndex.get(key(MeasurementKind.SUN_ELEVATION, Level.UNSPECIFIED, Statistic.INSTANT, null, at));
			if (v == null) {
				v = solar == null ? null
						: solar.getValues().stream().filter(x -> x.getKind() == MeasurementKind.SUN_ELEVATION && at.equals(x.getValidAt()))
								.findFirst().orElse(null);
			}
			return v != null && v.isSetValue() ? OptionalDouble.of(v.getValue()) : OptionalDouble.empty();
		}

		List<Double> mosmixSeries(MeasurementKind kind, Level level, Statistic statistic, Duration period, Predicate<Instant> when) {
			return mosmixValues(v -> v.getKind() == kind && v.getLevel() == level && v.getStatistic() == statistic
					&& (period == null ? !v.isSetPeriod() : period.equals(v.getPeriod())) && when.test(v.getValidAt()));
		}

		List<Double> mosmixValues(Predicate<MeasuredValue> filter) {
			if (mosmix == null) {
				return List.of();
			}
			return mosmix.getValues().stream().filter(filter).filter(MeasuredValue::isSetValue).map(MeasuredValue::getValue).toList();
		}

		List<Integer> mosmixCodes(Predicate<Instant> when) {
			if (mosmix == null) {
				return List.of();
			}
			return mosmix.getValues().stream().filter(v -> v.getKind() == MeasurementKind.SIGNIFICANT_WEATHER && v.isSetCode()
					&& when.test(v.getValidAt())).map(MeasuredValue::getCode).toList();
		}

		/** The UV product's daily maximum ends at UTC midnight after the day; that is the local day closest to it. */
		Optional<Double> uvMax(LocalDate date) {
			if (uv == null) {
				return Optional.empty();
			}
			Instant end = date.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
			return uv.getValues().stream().filter(v -> v.getKind() == MeasurementKind.UV_INDEX && end.equals(v.getValidAt()))
					.filter(MeasuredValue::isSetValue).map(MeasuredValue::getValue).findFirst();
		}

		void notes(Outlook outlook) {
			Map<SourceDataset, String> used = new LinkedHashMap<>();
			if (mosmix != null) {
				used.put(mosmix, mosmixCloudUsed ? "Temperatur, Wind, Niederschlag, Wetter, Sonnenschein, Bewölkung/Strahlung wo ICON-D2 fehlt"
						: "Temperatur, Wind, Niederschlag, Wetter, Sonnenschein");
			}
			if (icon != null && iconUsed) {
				used.put(icon, "Bewölkung, Strahlung direkt und diffus");
			}
			bound.stream().skip(1).flatMap(b -> of(b).stream()).forEach(d -> used.put(d, "zum Vergleich: Temperatur, Strahlung"));
			if (uv != null && !outlook.getDays().stream().noneMatch(DayOutlook::isSetUvIndexMax)) {
				used.put(uv, "UV-Index (Tagesmaximum)");
			}
			if (solar != null) {
				used.put(solar, "Sonnenstand, Sonnenauf- und -untergang");
			}
			if (station != null && outlook.getObservation() != null) {
				used.put(station, "gemessen jetzt: Temperatur, Luftfeuchte, Wind, Strahlung, UV, Regenzähler");
			}
			for (Map.Entry<SourceDataset, String> e : used.entrySet()) {
				SourceDataset d = e.getKey();
				SourceNote n = OutlookFactory.eINSTANCE.createSourceNote();
				n.setQuantities(e.getValue());
				n.setProviderId(d.getProviderId());
				n.setProductId(d.getProductId());
				n.setLocation(d.getStationId() != null ? "Station " + d.getStationId()
						: d.getCell() != null ? "Zelle " + d.getCell().getI() + "," + d.getCell().getJ() + " (" + d.getCell().getGridId() + ")"
						: "berechnet");
				n.setStationId(d.getStationId());
				if (d.isSetDistanceMeters()) {
					n.setDistanceMeters(d.getDistanceMeters());
				}
				if (d.getIssuedAt() != null) {
					n.setIssuedAt(Date.from(d.getIssuedAt()));
				}
				outlook.getSources().add(n);
			}
		}
	}
}
