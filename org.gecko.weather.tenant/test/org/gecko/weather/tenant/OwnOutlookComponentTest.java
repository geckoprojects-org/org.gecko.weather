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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.SiteEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OwnOutlookComponentTest {

	private final SiteRegistry registry = mock(SiteRegistry.class);
	private final WeatherService weather = mock(WeatherService.class);
	private String owner = "anna";
	private OwnOutlookComponent service;

	@BeforeEach
	void setUp() {
		List<Site> all = List.of(site("home", "anna"), site("office", "bert"), site("nobody", null));
		when(registry.list()).thenReturn(all);
		all.forEach(s -> when(registry.get(s.getId())).thenReturn(Optional.of(s)));
		when(weather.report(any())).thenReturn(Optional.empty());
		service = new OwnOutlookComponent(() -> owner, registry, weather, OutlookFactory.eINSTANCE);
	}

	@Test
	void everybodySeesTheirOwnSites() {
		assertThat(service.sites().getSites()).extracting(SiteEntry::getId).containsExactly("home");
		assertThat(service.outlook("home").getSiteId()).isEqualTo("home");
		owner = "bert";
		assertThat(service.sites().getSites()).extracting(SiteEntry::getId).containsExactly("office");
	}

	@Test
	void anotherSiteIsUnknownAndItsReportNotEvenRead() {
		for (String id : new String[] { "office", "nobody", "nowhere", null }) {
			assertThatThrownBy(() -> service.outlook(id)).isInstanceOf(UnknownSiteException.class);
		}
		verify(weather, never()).report(any());
	}

	@Test
	void withoutAVerifiedOwnerThereIsNothing() {
		OwnOutlookComponent real = new OwnOutlookComponent(new TokenCaller(), registry, weather, OutlookFactory.eINSTANCE);
		assertThatThrownBy(real::sites).isInstanceOf(SecurityException.class);
		assertThatThrownBy(() -> real.outlook("home")).isInstanceOf(SecurityException.class);
	}

	private static Site site(String id, String owner) {
		Site site = WeatherFactory.eINSTANCE.createSite();
		site.setId(id);
		site.setName(id);
		site.setActive(true);
		if (owner != null) {
			site.getAttributes().put(Owners.ATTRIBUTE, owner);
		}
		return site;
	}

}
