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

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.gecko.weather.api.WeatherConnection;
import org.gecko.weather.api.WeatherConnection.State;
import org.junit.jupiter.api.Test;

class WeatherOutlookComponentTest {

	@Test
	void theStateThatNeedsAttentionMostIsTold() {
		assertThat(WeatherOutlookComponent.connection(List.of())).as("nothing is fetched from another server").isEmpty();
		assertThat(WeatherOutlookComponent.connection(of(State.CONNECTED))).contains(State.CONNECTED);
		assertThat(WeatherOutlookComponent.connection(of(State.CONNECTED, State.PENDING))).contains(State.PENDING);
		assertThat(WeatherOutlookComponent.connection(of(State.PENDING, State.FAILED, State.CONNECTED))).contains(State.FAILED);
	}

	private static List<WeatherConnection> of(State... states) {
		return List.of(states).stream().<WeatherConnection>map(Known::new).toList();
	}

	private record Known(State state) implements WeatherConnection {

		@Override
		public State check(Duration patience) {
			return state;
		}

		@Override
		public Optional<Instant> lastContact() {
			return Optional.empty();
		}

		@Override
		public Optional<Instant> keptUntil() {
			return Optional.empty();
		}

		@Override
		public String name() {
			return "default";
		}

		@Override
		public void purge() {
			throw new UnsupportedOperationException();
		}

	}

}
