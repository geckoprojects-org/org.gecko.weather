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
package org.gecko.weather.provider.ecowitt;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.MeasurementKind;
import org.gecko.weather.model.weather.SourceDataset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ReceiverStationTest {

	private static final String TOPIC = "weather-companion/stations/garden/state";
	/** The example of the receiver's README; the portal's tests send it too. */
	private static final String TELEGRAM = telegram();

	private final WeatherDataSink sink = mock(WeatherDataSink.class);
	private final Clock clock = mock(Clock.class);
	private final List<SourceDataset> kept = new ArrayList<>();
	private Instant now = Instant.parse("2026-12-31T09:00:00Z");
	private ReceiverStation station;

	@BeforeEach
	void setUp() {
		when(clock.instant()).thenAnswer(c -> now);
		doAnswer(c -> kept.add(c.getArgument(1))).when(sink).append(eq("station"), any());
		station = station("");
	}

	@Test
	void aTelegramBecomesMeasurements() {
		send(TOPIC, TELEGRAM);

		SourceDataset d = kept.getFirst();
		assertThat(d.getStationId()).isEqualTo("00342b");
		assertThat(d.getIssuedAt()).as("its receiver has no clock").isEqualTo(now);
		assertThat(value(d, MeasurementKind.AIR_TEMPERATURE)).isEqualTo(21.04);
		assertThat(value(d, MeasurementKind.GLOBAL_RADIATION)).isEqualTo(10.0);
		assertThat(value(d, MeasurementKind.BATTERY_LEVEL)).isEqualTo(1.0);
		assertThat(value(d, MeasurementKind.SIGNAL_STRENGTH)).isEqualTo(-78);
	}

	@Test
	void whatTheSensorDidNotSendIsMissingAndNotZero() {
		send(TOPIC, "{\"id\":\"00342b\",\"humidity\":57,\"temperature_C\":null,\"uvi\":\"x\"}");
		assertThat(kept.getFirst().getValues()).extracting(MeasuredValue::getKind).containsExactly(MeasurementKind.RELATIVE_HUMIDITY);
	}

	@Test
	void oneIsKeptPerIntervalWithTheStrongestGust() {
		send(TOPIC, gust(2));
		for (int gust : new int[] { 3, 9, 4 }) {
			now = now.plusSeconds(9);
			send(TOPIC, gust(gust));
		}
		assertThat(kept).hasSize(1);
		now = now.plusSeconds(120);
		send(TOPIC, gust(1));
		assertThat(kept).hasSize(2);
		assertThat(value(kept.get(1), MeasurementKind.WIND_GUST)).isEqualTo(9);
	}

	@Test
	void theReceiversTimeCountsUnlessItsClockIsOff() {
		send(TOPIC, "{\"id\":\"1\",\"time\":\"2026-12-31T08:59:58Z\",\"humidity\":57}");
		now = now.plusSeconds(600);
		send(TOPIC, "{\"id\":\"1\",\"time\":\"1970-01-01T00:00:07Z\",\"humidity\":57}");
		now = now.plusSeconds(600);
		send(TOPIC, "{\"id\":\"1\",\"time\":\"yesterday\",\"humidity\":57}");
		assertThat(kept).extracting(SourceDataset::getIssuedAt).containsExactly(Instant.parse("2026-12-31T08:59:58Z"),
				Instant.parse("2026-12-31T09:10:00Z"), now);
	}

	@Test
	void whatTheBrokerHadKeptIsOldAndWhatIsNoTelegramIsNone() {
		station.received(TOPIC, TELEGRAM.getBytes(StandardCharsets.UTF_8), true);
		for (String bad : new String[] { "", "online", "[]", "{", "{\"id\":5}", "{\"id\":\"../x\"}", "{\"temperature_C\":3}", " ".repeat(5000) + TELEGRAM }) {
			send(TOPIC, bad);
		}
		send("weather-companion/stations/garden/status", "offline");
		assertThat(kept).isEmpty();
		assertThatThrownBy(() -> ReceiverTelegram.read("[1]")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void aTestTelegramIsNeitherKeptNorTakenForTheStation() {
		String gusty = "{\"id\":\"00ffff\",\"wind_max_m_s\":50,\"test\":";
		for (String test : new String[] { "true", "1", "\"true\"", "null" }) {
			send(TOPIC, gusty + test + "}");
		}
		assertThat(kept).isEmpty();
		send(TOPIC, gust(3).replace("}", ",\"test\":false}"));
		assertThat(kept).hasSize(1);
		assertThat(kept.getFirst().getStationId()).isEqualTo("00342b");
		assertThat(value(kept.getFirst(), MeasurementKind.WIND_GUST)).isEqualTo(3);
	}

	@Test
	void theReceiverIsThereAsItLastSaid() {
		assertThat(station.isConnected()).as("no broker configured").isFalse();
		assertThat(station.isOnline()).isFalse();
		String status = TOPIC.replace("/state", "/status");
		station.received(status, "online".getBytes(StandardCharsets.UTF_8), true);
		assertThat(station.isOnline()).as("the broker had kept it").isTrue();
		send(status, "nonsense");
		assertThat(station.isOnline()).isTrue();
		send(status, "offline");
		assertThat(station.isOnline()).isFalse();
		send(status, "online");
		send(TOPIC, TELEGRAM);
		send(status.replace("garden", "roof"), "offline");
		assertThat(station.isOnline()).as("another receiver").isTrue();
		send(status, "offline");
		send(status.replace("garden", "roof"), "online");
		assertThat(station.isOnline()).as("ours").isFalse();
	}

	@Test
	void aTestIsRememberedAndATelegramIsNone() {
		send(TOPIC, TELEGRAM);
		assertThat(station.lastTest()).isEmpty();
		send(TOPIC, "{\"id\":\"00342b\",\"humidity\":57,\"test\":true}");
		assertThat(station.lastTest()).contains(now);
		assertThat(station.isOnline()).as("heard, without a word about itself").isTrue();
	}

	@Test
	void aNeighboursStationDoesNotMixIn() {
		send(TOPIC, TELEGRAM);
		now = now.plusSeconds(600);
		send(TOPIC, TELEGRAM.replace("00342b", "00ffff"));
		send(TOPIC.replace("garden", "roof"), TELEGRAM);
		assertThat(kept).hasSize(1);
		station = station("00FFFF");
		send(TOPIC, TELEGRAM);
		assertThat(kept).hasSize(1);
		send(TOPIC, TELEGRAM.replace("00342b", "00ffff"));
		assertThat(kept).hasSize(2);
	}

	@Test
	void aTelegramBeforeItsSiteIsThereIsNotCounted() {
		doThrow(new UnknownSiteException("station")).when(sink).append(any(), any());
		send(TOPIC, gust(7));
		doAnswer(c -> kept.add(c.getArgument(1))).when(sink).append(any(), any());
		now = now.plusSeconds(9);
		send(TOPIC, gust(1));
		assertThat(value(kept.getFirst(), MeasurementKind.WIND_GUST)).isEqualTo(7);
	}

	private static String telegram() {
		try {
			return TestSupport.lines("receiver-state.json").getFirst();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private ReceiverStation station(String sensor) {
		ReceiverStation.Config config = mock(ReceiverStation.Config.class);
		when(config.url()).thenReturn("");
		when(config.siteId()).thenReturn("station");
		when(config.interval()).thenReturn("PT2M");
		when(config.sensorId()).thenReturn(sensor);
		return new ReceiverStation(sink, config, clock);
	}

	private void send(String topic, String text) {
		station.received(topic, text.getBytes(StandardCharsets.UTF_8), false);
	}

	private static String gust(int speed) {
		return "{\"id\":\"00342b\",\"wind_max_m_s\":" + speed + "}";
	}

	private static double value(SourceDataset d, MeasurementKind kind) {
		return d.getValues().stream().filter(v -> v.getKind() == kind).findFirst().orElseThrow().getValue();
	}

}
