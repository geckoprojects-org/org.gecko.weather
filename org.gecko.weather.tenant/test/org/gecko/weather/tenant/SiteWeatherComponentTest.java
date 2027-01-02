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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.eclipse.fennec.services.common.CallPrincipal;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.BindingOrigin;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.model.weather.WeatherReport;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SiteWeatherComponentTest {

	private static final WeatherFactory F = WeatherFactory.eINSTANCE;

	private final SiteRegistry registry = mock(SiteRegistry.class);
	private final WeatherService weather = mock(WeatherService.class);
	private String owner = "anna";
	private final SiteWeatherComponent service = new SiteWeatherComponent(() -> owner, registry, weather);

	@BeforeEach
	void sites() {
		Site home = site("home", "anna", true);
		Site office = site("office", "bert", true);
		Site old = site("old", "anna", false);
		Site nobodys = site("nobodys", null, true);
		List<Site> all = List.of(home, office, old, nobodys);
		when(registry.list()).thenReturn(all);
		all.forEach(s -> when(registry.get(s.getId())).thenReturn(Optional.of(s)));
		WeatherReport report = F.createWeatherReport();
		report.getDatasets().add(dataset("near", Origin.STATION));
		report.getDatasets().add(dataset("far", Origin.STATION));
		report.getDatasets().add(dataset(null, Origin.COMPUTED));
		when(weather.report("home")).thenReturn(Optional.of(report));
	}

	@AfterEach
	void nobodyCalls() {
		CallPrincipal.clear();
	}

	@Test
	void anOwnerSeesTheirActiveSitesOnly() {
		assertThat(service.sites()).extracting(Site::getId).containsExactly("home");
		owner = "bert";
		assertThat(service.sites()).extracting(Site::getId).containsExactly("office");
		owner = "carla";
		assertThat(service.sites()).isEmpty();
	}

	@Test
	void theOwnerIsNotHandedOutAndTheStoredSiteStaysAsItIs() {
		Site shown = service.sites().get(0);

		assertThat(shown.getAttributes().containsKey(Owners.ATTRIBUTE)).isFalse();
		assertThat(shown.getBindings()).hasSize(1);
		Site stored = registry.get("home").orElseThrow();
		assertThat(stored.getAttributes().get(Owners.ATTRIBUTE)).isEqualTo("anna");
		assertThat(stored.getBindings()).hasSize(2);
	}

	@Test
	void aForeignAnUnknownAnInactiveAndAnOwnerlessSiteGetTheSameAnswer() {
		for (String id : new String[] { "office", "nowhere", "old", "nobodys", null }) {
			assertThatThrownBy(() -> service.datasets(id)).isInstanceOf(UnknownSiteException.class)
					.hasMessage(new UnknownSiteException(id).getMessage());
			assertThatThrownBy(() -> service.dataset(id, "dwd", "MOSMIX_L", "near")).isInstanceOf(UnknownSiteException.class);
		}
	}

	@Test
	void onlyTheChosenStationIsHandedOutAndNothingComputed() {
		assertThat(service.datasets("home")).extracting(SourceDataset::getStationId).containsExactly("near");
		assertThat(service.datasets("home").get(0).getValues()).isEmpty();
		assertThat(service.dataset("home", "dwd", "MOSMIX_L", "near").getValues()).hasSize(1);
		assertThat(service.dataset("home", "dwd", "MOSMIX_L", "far")).isNull();
		assertThat(service.dataset("home", "dwd", "OTHER", "near")).isNull();
	}

	@Test
	void anAddedStationIsHandedOutToo() {
		registry.get("home").orElseThrow().getBindings().getLast().setOrigin(BindingOrigin.MANUAL);
		assertThat(service.datasets("home")).extracting(SourceDataset::getStationId).containsExactly("near", "far");
		assertThat(service.dataset("home", "dwd", "MOSMIX_L", "far")).isNotNull();
		assertThat(service.sites().getFirst().getBindings()).hasSize(2);
	}

	@Test
	void aCallWithoutAVerifiedOwnerIsRefused() {
		SiteWeatherComponent real = new SiteWeatherComponent(new TokenCaller(), registry, weather);

		assertThatThrownBy(real::sites).isInstanceOf(SecurityException.class);
		assertThatThrownBy(() -> real.datasets("home")).isInstanceOf(SecurityException.class);
	}

	private static Site site(String id, String owner, boolean active) {
		Site site = F.createSite();
		site.setId(id);
		site.setActive(active);
		if (owner != null) {
			site.getAttributes().put(Owners.ATTRIBUTE, owner);
		}
		site.getBindings().add(binding("near", 0));
		site.getBindings().add(binding("far", 1));
		return site;
	}

	private static StationBinding binding(String station, int rank) {
		StationBinding b = F.createStationBinding();
		b.setProviderId("dwd");
		b.setProductId("MOSMIX_L");
		b.setRank(rank);
		b.setStation(F.createStation());
		b.getStation().setId(station);
		return b;
	}

	private static SourceDataset dataset(String station, Origin origin) {
		SourceDataset d = F.createSourceDataset();
		d.setProviderId("dwd");
		d.setProductId("MOSMIX_L");
		d.setStationId(station);
		d.setOrigin(origin);
		d.getValues().add(F.createMeasuredValue());
		return d;
	}

}
