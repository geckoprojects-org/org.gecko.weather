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

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;

import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.provider.ecowitt.model.rtl433.Reading;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * An own station whose radio receiver publishes over MQTT. What arrives is appended to one site, sampled
 * at an interval with the gust as the maximum over it. Without a broker configured it does nothing.
 * <p>
 * One station: the first topic and sensor heard are the ones listened to until the next start, unless the
 * configuration names the sensor. A neighbour's station on the same receiver so does not mix in.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
@Designate(ocd = ReceiverStation.Config.class)
@Component(name = ReceiverStation.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = ReceiverStation.class, immediate = true)
public class ReceiverStation {

	public static final String PID = "org.gecko.weather.provider.ecowitt.receiver";

	private static final Logger LOG = System.getLogger(ReceiverStation.class.getName());
	private static final String STATE = "/state";
	private static final int MAX_BYTES = 4096;
	/** A receiver's clock further off than this is not believed. */
	private static final Duration CLOCK = Duration.ofMinutes(2);

	@ObjectClassDefinition(name = "Gecko Weather station receiver", description = "An own WS90 whose receiver publishes over MQTT")
	public @interface Config {
		@AttributeDefinition(description = "The broker, ssl://host:8883 or tcp://host:1883. Empty: no station.")
		String url() default "";

		@AttributeDefinition(description = "Where the stations publish: <topic>/<station>/state and /status; + for any station.")
		String topic() default "weather-companion/stations/+";

		@AttributeDefinition(description = "The sensor id as the receiver writes it, 00342b say. Empty: the first one heard.")
		String sensorId() default "";

		@AttributeDefinition(description = "Id of the site the measurements are kept at.")
		String siteId() default "station";

		@AttributeDefinition(description = "How often a telegram is kept, ISO-8601. The station sends about every 9 s.")
		String interval() default "PT2M";

		@AttributeDefinition(description = "PKCS12 file with the client's certificate and key.")
		String keystore() default "";

		String _keystore_password() default "";

		@AttributeDefinition(description = "PKCS12 file with the CA of the broker. Empty: the platform's CAs.")
		String truststore() default "";

		String _truststore_password() default "";

		String attribution() default "Eigene Wetterstation";

		String licence() default "private";
	}

	private final WeatherDataSink sink;
	private final Clock clock;
	private final String siteId;
	private final Duration interval;
	private final StationDatasets.Product product;
	private final String wantedSensor;
	private final MqttLink link;

	/** Topic and sensor listened to; touched by the client's thread only, like what follows. */
	private String heard;
	private String ignored = "";
	private Instant keptAt = Instant.EPOCH;
	private Double gustMax;

	@Activate
	public ReceiverStation(@Reference WeatherDataSink sink, Config config) {
		this(sink, config, Clock.systemUTC());
	}

	ReceiverStation(WeatherDataSink sink, Config config, Clock clock) {
		this.sink = sink;
		this.clock = clock;
		this.siteId = config.siteId();
		this.interval = Duration.parse(config.interval());
		this.product = new StationDatasets.Product(EcowittStation.PROVIDER_ID, StationModel.WS90.name(), config.licence(), config.attribution());
		this.wantedSensor = config.sensorId().strip().toLowerCase();
		if (config.url().isBlank()) {
			link = null;
			LOG.log(Level.INFO, "[station] no broker configured, no station");
			return;
		}
		link = new MqttLink(config.url().strip(),
				new MqttLink.Stores(config.keystore(), config._keystore_password(), config.truststore(), config._truststore_password()),
				new String[] { config.topic() + STATE, config.topic() + "/status" }, this::received);
	}

	@Deactivate
	void deactivate() {
		if (link != null) {
			link.close();
		}
	}

	/** @param retained the broker had kept it: a former telegram, or whether the receiver is there */
	void received(String topic, byte[] payload, boolean retained) {
		if (payload.length > MAX_BYTES) {
			return;
		}
		String text = new String(payload, StandardCharsets.UTF_8);
		if (!topic.endsWith(STATE)) {
			LOG.log(Level.INFO, "[station] {0}: {1}", topic, text.equals("online") || text.equals("offline") ? text : "?");
			return;
		}
		if (retained) {
			return;
		}
		ReceiverTelegram telegram;
		try {
			telegram = ReceiverTelegram.read(text);
		} catch (IllegalArgumentException e) {
			LOG.log(Level.DEBUG, "[station] {0}: {1}", topic, e.getMessage());
			return;
		}
		if (telegram.test()) {
			Reading r = telegram.reading();
			LOG.log(Level.INFO, "[station] test telegram from {0} sensor {1}, not kept: {2} °C, {3} %, wind {4} m/s, gust {5} m/s", topic,
					telegram.sensorId(), r.getTemperature(), r.getHumidity(), r.getWindAverage(), r.getWindGust());
			return;
		}
		if (isOurs(topic, telegram.sensorId())) {
			keep(telegram);
		}
	}

	private boolean isOurs(String topic, String sensorId) {
		String from = topic + " sensor " + sensorId;
		if (from.equals(heard)) {
			return true;
		}
		if (heard == null && (wantedSensor.isEmpty() || wantedSensor.equals(sensorId))) {
			heard = from;
			LOG.log(Level.INFO, "[station] listening to {0}", from);
			return true;
		}
		if (!from.equals(ignored)) {
			ignored = from;
			LOG.log(Level.INFO, "[station] ignored: {0}; the station here is {1}", from, heard == null ? wantedSensor : heard);
		}
		return false;
	}

	private void keep(ReceiverTelegram telegram) {
		Instant now = clock.instant();
		Reading reading = telegram.reading();
		if (reading.getWindGust() != null && (gustMax == null || reading.getWindGust() > gustMax)) {
			gustMax = reading.getWindGust();
		}
		Instant at = telegram.time() != null && Duration.between(telegram.time(), now).abs().compareTo(CLOCK) <= 0 ? telegram.time() : now;
		if (at.isBefore(keptAt.plus(interval))) {
			return;
		}
		SourceDataset dataset = StationDatasets.observation(reading, at, product, telegram.sensorId(), gustMax, interval);
		if (dataset.getValues().isEmpty()) {
			return;
		}
		try {
			sink.append(siteId, dataset);
			keptAt = at;
			gustMax = null;
		} catch (UnknownSiteException e) {
			LOG.log(Level.DEBUG, "[station] its site is not there yet");
		}
	}

}
