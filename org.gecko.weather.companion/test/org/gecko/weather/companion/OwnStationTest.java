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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.model.weather.Site;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

class OwnStationTest {

	private final WeatherRepository repository = mock(WeatherRepository.class);

	@Test
	void theStationHasASiteWithAllThatMeasurementsNeed() {
		Site site = station("ssl://broker:8883", "51.05", "13.74", "Europe/Berlin").site().orElseThrow();
		assertThat(site.getId()).isEqualTo("station");
		assertThat(site.getName()).isEqualTo("Eigene Wetterstation");
		assertThat(site.isActive()).isTrue();
		assertThat(site.getPosition().getLatitude()).isEqualTo(51.05);
		assertThat(site.getTimeZone()).as("without it no measurement is stored").isEqualTo("Europe/Berlin");
		verify(repository).saveSite(site);
	}

	@Test
	void withoutABrokerOrAUsablePlaceThereIsNone() {
		assertThat(station("", "51.05", "13.74", "Europe/Berlin").site()).isEmpty();
		assertThat(station("ssl://b", "", "", "Europe/Berlin").site()).isEmpty();
		assertThat(station("ssl://b", "51,05", "13.74", "Europe/Berlin").site()).isEmpty();
		assertThat(station("ssl://b", "NaN", "13.74", "Europe/Berlin").site()).isEmpty();
		assertThat(station("ssl://b", "91", "13.74", "Europe/Berlin").site()).isEmpty();
		assertThat(station("ssl://b", "51.05", "13.74", "Mars/Base").site()).isEmpty();
		verify(repository, never()).saveSite(any());
	}

	@Test
	void measurementsStayWithTheirPlace() {
		Site former = station("ssl://b", "51.05", "13.74", "Europe/Berlin").site().orElseThrow();
		when(repository.loadSite("station")).thenReturn(Optional.of(former));

		station("ssl://b", "51.0501", "13.74", "Europe/Berlin");
		verify(repository, never()).deleteSite(any());

		Site moved = station("ssl://b", "51.06", "13.74", "Europe/Berlin").site().orElseThrow();
		InOrder order = inOrder(repository);
		order.verify(repository).deleteSite("station");
		order.verify(repository).saveSite(moved);

		station("ssl://b", "", "", "Europe/Berlin");
		station("", "51.05", "13.74", "Europe/Berlin");
		verify(repository, times(3)).deleteSite("station");
	}

	private OwnStation station(String url, String latitude, String longitude, String zone) {
		OwnStation.Config config = mock(OwnStation.Config.class);
		when(config.url()).thenReturn(url);
		when(config.name()).thenReturn(" ");
		when(config.latitude()).thenReturn(latitude);
		when(config.longitude()).thenReturn(longitude);
		when(config.timeZone()).thenReturn(zone);
		return new OwnStation(repository, config);
	}

}
