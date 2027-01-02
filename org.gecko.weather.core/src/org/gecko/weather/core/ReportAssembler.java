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
package org.gecko.weather.core;

import static java.util.Objects.requireNonNull;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.gecko.weather.api.Reports;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherConstants;
import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.model.weather.WeatherReport;

/**
 * {@link WeatherDataSink}: the one place a report changes. Loads the site's report, applies the
 * change, refreshes the computed solar part over the new horizon, saves. Per site, changes are
 * serialised; one file per site makes that enough.
 * <p>
 * A dataset is identified by provider, product <em>and</em> location: a site bound to three MOSMIX
 * stations holds three MOSMIX datasets side by side, and a refresh replaces each by its own
 * station. {@code replace} archives the dataset it replaces, but what that had said about the last
 * hours before the new one begins stays: an issue knows nothing of the time before itself, and a page
 * that looks back would be empty after every refresh. {@code append} keeps a rolling window per
 * streaming product and drops what falls out of it <em>without</em> archiving — a file per minute
 * would be noise, and the forecast history {@code INT-17} asks for is in the replaced issues. Noted
 * as an open point in the plan.
 *
 * @author Mark Hoffmann
 * @since 03.10.2026
 */
public class ReportAssembler implements WeatherDataSink {

	/** As far as anybody looks back at a forecast. */
	static final Duration LOOK_BACK = Duration.ofHours(12);

	private final WeatherRepository repository;
	private final SolarDatasets solar;
	private final CoreSettings settings;
	private final Clock clock;
	private final Consumer<String> announce;
	private final ConcurrentHashMap<String, Object> locks = new ConcurrentHashMap<>();

	public ReportAssembler(WeatherRepository repository, SolarDatasets solar, CoreSettings settings, Clock clock) {
		this(repository, solar, settings, clock, siteId -> {
		});
	}

	/** @param announce told the site's id after each {@link #replace} */
	ReportAssembler(WeatherRepository repository, SolarDatasets solar, CoreSettings settings, Clock clock, Consumer<String> announce) {
		this.repository = requireNonNull(repository, "repository");
		this.solar = requireNonNull(solar, "solar");
		this.settings = requireNonNull(settings, "settings");
		this.clock = requireNonNull(clock, "clock");
		this.announce = requireNonNull(announce, "announce");
	}

	@Override
	public void replace(String siteId, SourceDataset dataset) {
		requireDataset(dataset);
		synchronized (lock(siteId)) {
			Site site = requireSite(siteId);
			WeatherReport report = loadOrCreate(siteId);
			SourceDataset fresh = EcoreUtil.copy(dataset);
			find(report, dataset).ifPresent(old -> {
				report.getDatasets().remove(old);
				keepWhatWentBefore(old, fresh);
				repository.archive(siteId, old);
			});
			report.getDatasets().add(fresh);
			report.getDatasets().removeIf(d -> isOfFormerStation(site, dataset, d));
			finish(site, report);
		}
		announce.accept(siteId);
	}

	@Override
	public void append(String siteId, SourceDataset partial) {
		requireDataset(partial);
		synchronized (lock(siteId)) {
			Site site = requireSite(siteId);
			WeatherReport report = loadOrCreate(siteId);
			SourceDataset target = find(report, partial).orElseGet(() -> {
				SourceDataset created = EcoreUtil.copy(partial);
				created.getValues().clear();
				report.getDatasets().add(created);
				return created;
			});
			for (MeasuredValue v : partial.getValues()) {
				target.getValues().add(EcoreUtil.copy(v));
			}
			// header moves forward with the newest piece
			if (target.getIssuedAt() == null || partial.getIssuedAt().isAfter(target.getIssuedAt())) {
				target.setIssuedAt(partial.getIssuedAt());
			}
			if (partial.getRetrievedAt() != null) {
				target.setRetrievedAt(partial.getRetrievedAt());
			}
			target.getValues().stream().map(MeasuredValue::getValidAt).max(Comparator.naturalOrder())
					.ifPresent(target::setHorizonEnd);
			Instant cutoff = clock.instant().minus(settings.streamWindow());
			target.getValues().removeIf(v -> v.getValidAt().isBefore(cutoff));
			// a station that was replaced: nothing is appended to it any more, so nothing else would clear it
			report.getDatasets().removeIf(d -> d != target && d.getStationId() != null && d.getOrigin() == partial.getOrigin()
					&& Objects.equals(d.getProviderId(), partial.getProviderId()) && Objects.equals(d.getProductId(), partial.getProductId())
					&& d.getValues().stream().allMatch(v -> v.getValidAt().isBefore(cutoff)));
			target.getValues().stream().map(MeasuredValue::getValidAt).min(Comparator.naturalOrder())
					.ifPresent(target::setHorizonStart);
			finish(site, report);
		}
	}

	/** Each value kept says itself which issue it is from. */
	private void keepWhatWentBefore(SourceDataset old, SourceDataset fresh) {
		Optional<Instant> begin = fresh.getValues().stream().map(MeasuredValue::getValidAt).min(Comparator.naturalOrder());
		if (begin.isEmpty()) {
			return;
		}
		Instant cutoff = clock.instant().minus(LOOK_BACK);
		List<MeasuredValue> before = old.getValues().stream()
				.filter(v -> v.getValidAt().isBefore(begin.get()) && !v.getValidAt().isBefore(cutoff)).toList();
		if (before.isEmpty()) {
			return;
		}
		fresh.getValues().addAll(0, EcoreUtil.copyAll(before));
		Instant first = before.stream().map(MeasuredValue::getValidAt).min(Comparator.naturalOrder()).orElseThrow();
		if (fresh.getHorizonStart() == null || first.isBefore(fresh.getHorizonStart())) {
			fresh.setHorizonStart(first);
		}
	}

	// --- internals -------------------------------------------------------------------------

	private void finish(Site site, WeatherReport report) {
		Instant now = clock.instant();
		refreshSolar(site, report, now);
		report.setGeneratedAt(now);
		repository.saveReport(report);
		if (repository.loadSite(site.getId()).isEmpty()) {
			// removed while this ran: nothing of it may stay behind
			repository.deleteSite(site.getId());
		}
	}

	/**
	 * The solar dataset covers the union of all other datasets' horizons, on the configured step;
	 * {@code DayInfo} covers every civil date in that range. Recomputed on every change, never archived.
	 */
	private void refreshSolar(Site site, WeatherReport report, Instant now) {
		report.getDatasets().removeIf(ReportAssembler::isSolar);
		report.getDays().clear();
		Optional<Instant> from = report.getDatasets().stream().map(SourceDataset::getHorizonStart).filter(i -> i != null)
				.min(Comparator.naturalOrder());
		Optional<Instant> to = report.getDatasets().stream().map(SourceDataset::getHorizonEnd).filter(i -> i != null)
				.max(Comparator.naturalOrder());
		if (from.isEmpty() || to.isEmpty()) {
			return;
		}
		Instant start = from.get().truncatedTo(java.time.temporal.ChronoUnit.HOURS);
		report.getDatasets().add(solar.positions(site, start, to.get(), settings.solarStep(), now));
		report.getDays().addAll(solar.days(site, start, to.get()));
	}

	/**
	 * Another station of the same product that the site is no longer bound to: nothing refreshes it any
	 * more, and the computed sun would reach back to its first hour for good.
	 */
	private static boolean isOfFormerStation(Site site, SourceDataset fresh, SourceDataset other) {
		if (other.getStationId() == null || !Objects.equals(fresh.getProviderId(), other.getProviderId())
				|| !Objects.equals(fresh.getProductId(), other.getProductId())) {
			return false;
		}
		List<String> bound = SiteRegistryImpl.stationIds(site, other.getProviderId(), other.getProductId());
		return !bound.isEmpty() && !bound.contains(other.getStationId()) && !other.getStationId().equals(fresh.getStationId());
	}

	private static boolean isSolar(SourceDataset d) {
		return WeatherConstants.COMPUTED_PROVIDER_ID.equals(d.getProviderId())
				&& WeatherConstants.SOLAR_PRODUCT_ID.equals(d.getProductId());
	}

	private WeatherReport loadOrCreate(String siteId) {
		return repository.loadReport(siteId).orElseGet(() -> {
			WeatherReport r = WeatherFactory.eINSTANCE.createWeatherReport();
			r.setSiteId(siteId);
			r.setGeneratedAt(clock.instant());
			return r;
		});
	}

	/** Same provider, product and location (station or cell) — see {@link Reports#sourceKey}. */
	private static Optional<SourceDataset> find(WeatherReport report, SourceDataset like) {
		return report.getDatasets().stream().filter(d -> Reports.sameSource(d, like)).findFirst();
	}

	private Site requireSite(String siteId) {
		return repository.loadSite(requireNonNull(siteId, "siteId")).orElseThrow(() -> new UnknownSiteException(siteId));
	}

	private static void requireDataset(SourceDataset dataset) {
		requireNonNull(dataset, "dataset");
		if (dataset.getProviderId() == null || dataset.getProductId() == null || dataset.getIssuedAt() == null) {
			throw new IllegalArgumentException("A dataset needs providerId, productId and issuedAt");
		}
		if (isSolar(dataset)) {
			throw new IllegalArgumentException("The solar dataset is computed by the service, not submitted");
		}
	}

	private Object lock(String siteId) {
		return locks.computeIfAbsent(siteId, k -> new Object());
	}

}
