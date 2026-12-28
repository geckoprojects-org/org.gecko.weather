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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.util.List;

import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.sites.SiteWeather;
import org.junit.jupiter.api.Test;

class FetchTest {

	private static final Instant NINE = Instant.parse("2026-12-28T09:00:00Z");
	private static final Instant THREE = Instant.parse("2026-12-28T15:00:00Z");

	private final SiteWeather server = mock(SiteWeather.class);
	private final Fetch fetch = new Fetch(Clock.systemUTC());

	@Test
	void aDatasetIsFetchedOnceUntilANewerOneIsIssued() {
		serve("home", NINE);
		assertThat(fetch.run(server)).isEqualTo(1);
		assertThat(fetch.run(server)).isZero();
		verify(server, times(1)).dataset(any(), any(), any(), any());

		serve("home", THREE);
		assertThat(fetch.run(server)).isEqualTo(1);
		assertThat(fetch.held().get("home").datasets()).extracting(SourceDataset::getIssuedAt).containsExactly(THREE);
	}

	@Test
	void aFailedRoundLeavesTheLastState() {
		serve("home", NINE);
		fetch.run(server);
		when(server.sites()).thenThrow(new IllegalStateException("away"));

		assertThatThrownBy(() -> fetch.run(server)).hasMessage("away");
		assertThat(fetch.held()).containsOnlyKeys("home");
	}

	@Test
	void aSiteThatIsNoLongerListedIsNoLongerHeld() {
		serve("home", NINE);
		fetch.run(server);
		when(server.sites()).thenReturn(List.of());

		fetch.run(server);

		assertThat(fetch.held()).isEmpty();
	}

	@Test
	void aSiteRemovedInBetweenDoesNotSpoilTheRound() {
		serve("home", NINE);
		Site gone = site("gone");
		Site home = site("home");
		when(server.sites()).thenReturn(List.of(gone, home));
		when(server.datasets("gone")).thenThrow(new UnknownSiteException("gone"));

		fetch.run(server);

		assertThat(fetch.held()).containsOnlyKeys("home");
	}

	private void serve(String id, Instant issued) {
		Site site = site(id);
		SourceDataset header = dataset(issued);
		SourceDataset full = dataset(issued);
		full.getValues().add(WeatherFactory.eINSTANCE.createMeasuredValue());
		when(server.sites()).thenReturn(List.of(site));
		when(server.datasets(id)).thenReturn(List.of(header));
		when(server.dataset(id, "dwd", "MOSMIX_L", "10487")).thenReturn(full);
	}

	private static Site site(String id) {
		Site site = WeatherFactory.eINSTANCE.createSite();
		site.setId(id);
		return site;
	}

	private static SourceDataset dataset(Instant issued) {
		SourceDataset d = WeatherFactory.eINSTANCE.createSourceDataset();
		d.setProviderId("dwd");
		d.setProductId("MOSMIX_L");
		d.setStationId("10487");
		d.setIssuedAt(issued);
		return d;
	}

}
