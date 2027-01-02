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

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.gecko.weather.api.Reports;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherConstants;
import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.sites.ShortForm;
import org.gecko.weather.sites.SiteWeather;

/**
 * Brings the stored sites of one connection up to date: sites, headers, then only the datasets that
 * are newer than the stored ones. The sites are listed every round, which also shows that the server is
 * there; headers only when something new is to be expected, see {@link #nextAsked}. A site is stored under {@code <connection>/<its id at the server>},
 * so that two connections never share one. Whatever fails leaves the stored state standing.
 * <p>
 * A site the server no longer lists is switched off at once and deleted after {@link #KEPT}: an
 * answer that is empty by mistake then costs nothing. The same time passes between the first refusal of
 * the access and the end of everything stored with it.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
class Fetch {

	/** Headers are asked for at least this often: an issue may come out of turn. */
	static final Duration AT_LEAST = Duration.ofHours(1);
	/** So long before the next issue is expected they are asked for every round. */
	static final Duration EARLY = Duration.ofMinutes(15);

	/** After the first time something due was not there; doubled each time up to {@link #AT_LEAST}. */
	static final Duration AGAIN = Duration.ofMinutes(5);

	/** How long a site that is gone, and a superseded dataset, stay on the disk. */
	static final Duration KEPT = Duration.ofDays(7);

	/** Site attribute: when the newest dataset of the site was fetched. */
	static final String FETCHED_AT = "portal.client.fetchedAt";
	/** Site attribute: since when the server does not list the site any more. */
	static final String GONE_SINCE = "portal.client.goneSince";
	/** Site attribute: since when the access is refused; with the site it outlasts a restart. */
	static final String REFUSED_SINCE = "portal.client.refusedSince";

	private final String prefix;
	private final WeatherRepository repository;
	private final WeatherDataSink sink;
	private final Clock clock;
	/** Site id → source → issue: a report has megabytes, too much to read again every round. */
	private final Map<String, Map<String, Instant>> issues = new HashMap<>();
	/** Site id → before this moment nothing new is expected at the server. */
	private final Map<String, Instant> quietUntil = new HashMap<>();
	/** Site id → how often in a row something due was not there. */
	private final Map<String, Integer> missed = new HashMap<>();
	/** How long after something was due it is asked for although the server announces; null while it does not. */
	private Duration grace;
	/** Guarded by this, like everything written: what is purged stays purged. */
	private boolean purged;

	Fetch(String connection, WeatherRepository repository, WeatherDataSink sink, Clock clock) {
		this.prefix = connection + "/";
		this.repository = repository;
		this.sink = sink;
		this.clock = clock;
	}

	/**
	 * One round. A site that fails does not keep the others from being fetched; the first failure is
	 * thrown at the end.
	 *
	 * @return how many datasets were new
	 */
	int run(SiteWeather server) {
		List<Site> listed = server.sites();
		Set<String> present = new HashSet<>();
		RuntimeException failure = null;
		int fetched = 0;
		for (Site site : listed) {
			String id = prefix + site.getId();
			try {
				fetched += update(id, site, server);
				present.add(id);
			} catch (UnknownSiteException e) {
				// removed between the two calls
			} catch (RuntimeException e) {
				present.add(id);
				failure = failure == null ? e : failure;
			}
		}
		for (Site stored : stored()) {
			if (!present.contains(stored.getId())) {
				gone(stored);
			}
		}
		if (failure != null) {
			throw failure;
		}
		return fetched;
	}

	/**
	 * While the server announces what is new, it is asked only for what is overdue.
	 *
	 * @param grace how long after the expected time that is; null if nothing is announced
	 */
	void announced(Duration grace) {
		this.grace = grace;
	}

	/** Has the headers asked for in the next round; an empty id stands for all sites. */
	void look(String siteId) {
		if (siteId.isEmpty()) {
			quietUntil.clear();
		} else {
			quietUntil.remove(prefix + siteId);
		}
	}

	/** Deletes every site of this connection; a round under way fails at its next write. */
	synchronized void purge() {
		purged = true;
		stored().forEach(s -> repository.deleteSite(s.getId()));
	}

	/** The time of the first refusal stands until the access is accepted. */
	synchronized void refused() {
		Instant now = clock.instant();
		for (Site site : stored()) {
			String since = site.getAttributes().get(REFUSED_SINCE);
			// one in the future is from a clock that was wrong
			if (since == null || Instant.parse(since).isAfter(now)) {
				site.getAttributes().put(REFUSED_SINCE, now.toString());
				write(() -> repository.saveSite(site));
			}
		}
	}

	synchronized void accepted() {
		for (Site site : stored()) {
			if (site.getAttributes().removeKey(REFUSED_SINCE) != null) {
				write(() -> repository.saveSite(site));
			}
		}
	}

	/**
	 * Deletes what was stored with an access refused for {@link #KEPT}. Only to be called on a refusal: that
	 * the server cannot be asked deletes nothing, however long it lasts.
	 *
	 * @return how many sites
	 */
	synchronized int expire() {
		int deleted = 0;
		for (Site site : stored()) {
			if (keptUntil(site).filter(until -> !clock.instant().isBefore(until)).isPresent()) {
				repository.deleteSite(site.getId());
				issues.remove(site.getId());
				quietUntil.remove(site.getId());
				deleted++;
			}
		}
		return deleted;
	}

	Optional<Instant> keptUntil() {
		return stored().stream().filter(Site::isActive).flatMap(s -> keptUntil(s).stream()).min(Comparator.naturalOrder());
	}

	private static Optional<Instant> keptUntil(Site site) {
		return Optional.ofNullable(site.getAttributes().get(REFUSED_SINCE)).map(since -> Instant.parse(since).plus(KEPT));
	}

	private synchronized void write(Runnable change) {
		if (purged) {
			throw new IllegalStateException("the connection is closed");
		}
		change.run();
	}

	/** The stored sites of this connection, those that are gone included. */
	List<Site> stored() {
		return repository.loadSites().stream().filter(s -> s.getId().startsWith(prefix)).toList();
	}

	private int update(String id, Site site, SiteWeather server) {
		Optional<Site> before = repository.loadSite(id);
		Site after = EcoreUtil.copy(site);
		after.setId(id);
		after.setActive(true);
		before.map(b -> b.getAttributes().get(FETCHED_AT)).ifPresent(at -> after.getAttributes().put(FETCHED_AT, at));
		boolean changed = before.isEmpty() || !EcoreUtil.equals(before.get(), after);
		if (!changed && clock.instant().isBefore(quietUntil.getOrDefault(id, Instant.MIN))) {
			return 0;
		}
		// whatever fails from here on is tried again next round
		quietUntil.remove(id);
		List<SourceDataset> headers = server.datasets(site.getId());
		if (changed) {
			write(() -> repository.saveSite(after));
		}
		Map<String, Instant> known = issues.computeIfAbsent(id, this::storedIssues);
		int fetched = 0;
		for (SourceDataset header : headers) {
			String source = Reports.sourceKey(header);
			if (Objects.equals(known.get(source), header.getIssuedAt())) {
				continue;
			}
			SourceDataset fresh = server.dataset(site.getId(), header.getProviderId(), header.getProductId(), header.getStationId());
			if (fresh != null) {
				write(() -> sink.replace(id, ShortForm.restore(fresh)));
				known.put(source, fresh.getIssuedAt());
				fetched++;
			}
		}
		dropOthers(id, known, headers);
		if (fetched > 0) {
			after.getAttributes().put(FETCHED_AT, clock.instant().toString());
			write(() -> repository.saveSite(after));
			repository.evictArchive(id, clock.instant().minus(KEPT));
		}
		Instant now = clock.instant();
		if (grace == null) {
			missed.remove(id);
			quietUntil.put(id, nextAsked(after, headers, now));
		} else {
			Instant overdue = nextDue(after, headers).plus(grace);
			int times = overdue.isAfter(now) || fetched > 0 ? 0 : missed.merge(id, 1, Integer::sum);
			if (times == 0) {
				missed.remove(id);
			}
			Duration wait = AGAIN.multipliedBy(1L << Math.min(times == 0 ? 0 : times - 1, 10));
			quietUntil.put(id, overdue.isAfter(now) ? overdue : now.plus(wait.compareTo(AT_LEAST) < 0 ? wait : AT_LEAST));
		}
		return fetched;
	}

	/**
	 * When the headers are worth asking for again. The server says for each dataset when it has got it and
	 * how often there is a new one; the next should be there as long after the last. What is late, missing
	 * or without such a promise is asked for every round.
	 */
	static Instant nextAsked(Site site, List<SourceDataset> headers, Instant now) {
		Instant early = nextDue(site, headers).minus(EARLY);
		return early.isBefore(now.plus(AT_LEAST)) ? early : now.plus(AT_LEAST);
	}

	/** The earliest of the headers; long past for what is missing or comes without a promise. */
	private static Instant nextDue(Site site, List<SourceDataset> headers) {
		boolean complete = site.getBindings().stream().filter(StationBinding.class::isInstance).map(StationBinding.class::cast)
				.allMatch(b -> headers.stream().anyMatch(h -> b.getStation().getId().equals(h.getStationId())));
		if (headers.isEmpty() || !complete) {
			return Instant.EPOCH;
		}
		return headers.stream().map(h -> h.getRetrievedAt() == null || h.getExpectedRefresh() == null ? Instant.EPOCH
				: h.getRetrievedAt().plus(h.getExpectedRefresh())).min(Comparator.naturalOrder()).orElseThrow();
	}

	private Map<String, Instant> storedIssues(String id) {
		return repository.loadReport(id).stream().flatMap(r -> r.getDatasets().stream()).filter(Fetch::isFetched)
				.collect(Collectors.toMap(Reports::sourceKey, SourceDataset::getIssuedAt, (a, b) -> b, HashMap::new));
	}

	/**
	 * Another station was chosen, say: what the server has another source of the same product for is not
	 * the site's any more. A product it says nothing about stays: a server that has just started has
	 * nothing yet, or one product before the other.
	 */
	private void dropOthers(String id, Map<String, Instant> known, List<SourceDataset> headers) {
		Set<String> current = headers.stream().map(Reports::sourceKey).collect(Collectors.toSet());
		Set<String> products = current.stream().map(Fetch::product).collect(Collectors.toSet());
		Set<String> former = known.keySet().stream().filter(k -> !current.contains(k) && products.contains(product(k)))
				.collect(Collectors.toSet());
		if (former.isEmpty()) {
			return;
		}
		Optional<WeatherReport> report = repository.loadReport(id);
		if (report.isPresent()) {
			report.get().getDatasets().removeIf(d -> former.contains(Reports.sourceKey(d)));
			write(() -> repository.saveReport(report.get()));
		}
		known.keySet().removeAll(former);
	}

	/** The part of a {@link Reports#sourceKey source key} before the place. */
	private static String product(String sourceKey) {
		return sourceKey.substring(0, sourceKey.indexOf('@'));
	}

	private void gone(Site site) {
		String since = site.getAttributes().get(GONE_SINCE);
		if (since == null) {
			site.setActive(false);
			site.getAttributes().put(GONE_SINCE, clock.instant().toString());
			write(() -> repository.saveSite(site));
		} else if (Instant.parse(since).plus(KEPT).isBefore(clock.instant())) {
			repository.deleteSite(site.getId());
			issues.remove(site.getId());
			quietUntil.remove(site.getId());
		}
	}

	/** The sun is computed here and in no header. */
	private static boolean isFetched(SourceDataset dataset) {
		return !WeatherConstants.COMPUTED_PROVIDER_ID.equals(dataset.getProviderId());
	}

}
