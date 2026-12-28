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
package org.gecko.weather.runtime.server;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.gecko.weather.api.IngestControl;
import org.gecko.weather.api.IngestControl.IngestStatus;
import org.gecko.weather.api.SiteRegistration;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.tenant.Owners;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SiteSetupTest {

	private static final SiteRegistration HOME = SiteRegistration.of("Home", 51.05, 13.74).withId("home");

	private final SiteSetup setup = new SiteSetup();

	@BeforeEach
	void wire() {
		setup.sites = mock(SiteRegistry.class);
		setup.ingest = mock(IngestControl.class);
		when(setup.ingest.status()).thenReturn(List.of());
		when(setup.sites.get("home")).thenReturn(Optional.empty());
	}

	@Test
	void aNewSiteIsRegisteredAndItsFirstRunStarted() {
		Site bound = site("MOSMIX_L");
		jobs("MOSMIX_L");
		when(setup.sites.register(HOME)).thenReturn(bound);

		setup.setUp(HOME);

		verify(setup.ingest).runNow("dwd", "MOSMIX_L");
	}

	@Test
	void aProviderThatComesLaterGetsTheSiteRebound() {
		Site unbound = site();
		Site bound = site("MOSMIX_L");
		when(setup.sites.register(HOME)).thenReturn(unbound);
		setup.setUp(HOME);
		verify(setup.ingest, never()).runNow(any(), any());

		jobs("MOSMIX_L");
		when(setup.sites.get("home")).thenReturn(Optional.of(unbound));
		when(setup.sites.rebind("home")).thenReturn(bound);
		setup.setUp(HOME);

		verify(setup.ingest).runNow("dwd", "MOSMIX_L");
	}

	@Test
	void nothingHappensWhileNothingChanges() {
		Site bound = site("MOSMIX_L");
		jobs("MOSMIX_L");
		when(setup.sites.get("home")).thenReturn(Optional.of(bound));
		when(setup.sites.rebind("home")).thenReturn(bound);

		setup.setUp(HOME);
		setup.setUp(HOME);

		verify(setup.sites, times(1)).rebind("home");
		verify(setup.sites, never()).register(any());
		// already bound by an earlier start: the regular poll serves it
		verify(setup.ingest, never()).runNow(any(), any());
	}

	@Test
	void aSiteWithoutAPositionIsRefused() {
		SiteSetup.Config config = mock(SiteSetup.Config.class);
		when(config.siteId()).thenReturn("home");
		when(config.latitude()).thenReturn(Double.NaN);

		assertThatThrownBy(() -> SiteSetup.registration(config)).isInstanceOf(IllegalArgumentException.class)
				.hasMessageContaining("home");
	}

	@Test
	void theIdStandsInForAMissingNameAndAnUnknownElevationStaysEmpty() {
		SiteSetup.Config config = mock(SiteSetup.Config.class);
		when(config.siteId()).thenReturn("home");
		when(config.name()).thenReturn("");
		when(config.latitude()).thenReturn(51.05);
		when(config.longitude()).thenReturn(13.74);
		when(config.elevation()).thenReturn(Double.NaN);

		SiteRegistration r = SiteSetup.registration(config);

		assertThat(r.name()).isEqualTo("home");
		assertThat(r.elevation()).isEmpty();
	}

	@Test
	void theConfiguredOwnerIsStoredWithTheSite() {
		SiteSetup.Config config = mock(SiteSetup.Config.class);
		when(config.siteId()).thenReturn("home");
		when(config.name()).thenReturn("Home");
		when(config.elevation()).thenReturn(Double.NaN);
		when(config.owner()).thenReturn("anna");

		assertThat(SiteSetup.registration(config).attributes()).containsEntry(Owners.ATTRIBUTE, "anna");
	}

	private void jobs(String product) {
		when(setup.ingest.status()).thenReturn(List.of(new IngestStatus("dwd", product, Optional.empty(), Optional.empty(),
				Optional.empty(), Optional.empty(), 0, Optional.empty(), false)));
	}

	private static Site site(String... products) {
		Site site = WeatherFactory.eINSTANCE.createSite();
		site.setId("home");
		for (String product : products) {
			StationBinding b = WeatherFactory.eINSTANCE.createStationBinding();
			b.setProviderId("dwd");
			b.setProductId(product);
			site.getBindings().add(b);
		}
		return site;
	}

}
