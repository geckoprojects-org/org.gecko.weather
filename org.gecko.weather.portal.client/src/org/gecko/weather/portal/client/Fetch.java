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
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.sites.ShortForm;
import org.gecko.weather.sites.SiteWeather;

/**
 * Brings what is held of one connection up to date: sites, headers, then only the datasets that are
 * newer than the held ones. Whatever fails leaves the last state standing.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
class Fetch {

	/** One site as last fetched. */
	record Held(Site site, List<SourceDataset> datasets, Instant fetchedAt) {
	}

	private final Clock clock;
	private volatile Map<String, Held> held = Map.of();

	Fetch(Clock clock) {
		this.clock = clock;
	}

	/**
	 * One round.
	 *
	 * @return how many datasets were new
	 */
	int run(SiteWeather server) {
		Map<String, Held> before = held;
		Map<String, Held> after = new LinkedHashMap<>();
		int fetched = 0;
		for (Site site : server.sites()) {
			String id = site.getId();
			List<SourceDataset> known = before.containsKey(id) ? before.get(id).datasets() : List.of();
			List<SourceDataset> current = new ArrayList<>();
			try {
				for (SourceDataset header : server.datasets(id)) {
					SourceDataset have = known.stream().filter(d -> sameSource(d, header)).findFirst().orElse(null);
					if (have == null || !Objects.equals(have.getIssuedAt(), header.getIssuedAt())) {
						SourceDataset fresh = server.dataset(id, header.getProviderId(), header.getProductId(), header.getStationId());
						if (fresh != null) {
							have = ShortForm.restore(fresh);
							fetched++;
						}
					}
					if (have != null) {
						current.add(have);
					}
				}
			} catch (UnknownSiteException e) {
				// removed between the two calls
				continue;
			}
			after.put(id, new Held(site, List.copyOf(current), clock.instant()));
		}
		held = Map.copyOf(after);
		return fetched;
	}

	/** What the last successful round brought, by site id. */
	Map<String, Held> held() {
		return held;
	}

	private static boolean sameSource(SourceDataset a, SourceDataset b) {
		return Objects.equals(a.getProviderId(), b.getProviderId()) && Objects.equals(a.getProductId(), b.getProductId())
				&& Objects.equals(a.getStationId(), b.getStationId());
	}

}
