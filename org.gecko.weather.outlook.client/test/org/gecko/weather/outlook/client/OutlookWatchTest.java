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
package org.gecko.weather.outlook.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.gecko.weather.outlook.WeatherOutlook;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.junit.jupiter.api.Test;

class OutlookWatchTest {

	private final OutlookWatch watch = new OutlookWatch(Clock.fixed(Instant.parse("2026-12-28T12:00:00Z"), ZoneOffset.UTC));

	@Test
	void withoutAServiceThereIsNothing() {
		assertThat(watch.fetch("home")).contains("No WeatherOutlook present", "nothing held yet");
		assertThat(watch.held()).isEmpty();
		assertThat(watch.fresh()).isFalse();
	}

	@Test
	void aFailedCallKeepsWhatIsHeldAndTheNextSuccessReplacesIt() {
		Outlook first = outlook();
		Outlook second = outlook();
		watch.service = mock(WeatherOutlook.class);
		when(watch.service.outlook("home")).thenReturn(first).thenThrow(new IllegalStateException("gone")).thenReturn(second);

		watch.fetch("home");
		assertThat(watch.fresh()).isTrue();

		assertThat(watch.fetch("home")).contains("Call failed", "gone", "outlook of home");
		assertThat(watch.held().orElseThrow().outlook()).isSameAs(first);
		assertThat(watch.fresh()).isFalse();

		watch.fetch("home");
		assertThat(watch.held().orElseThrow().outlook()).isSameAs(second);
		assertThat(watch.fresh()).isTrue();
	}

	@Test
	void anUnregisteredServiceLeavesTheLastOutlook() {
		watch.service = mock(WeatherOutlook.class);
		when(watch.service.outlook("home")).thenReturn(outlook());
		watch.fetch("home");

		watch.service = null;

		assertThat(watch.fetch("home")).contains("No WeatherOutlook present", "outlook of home");
		assertThat(watch.held()).isPresent();
	}

	private static Outlook outlook() {
		Outlook outlook = OutlookFactory.eINSTANCE.createOutlook();
		outlook.setSiteId("home");
		return outlook;
	}

}
