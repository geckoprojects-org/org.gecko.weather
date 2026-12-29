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

import java.io.StringReader;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Map;
import java.util.function.Consumer;

import org.gecko.weather.provider.ecowitt.model.rtl433.Reading;
import org.gecko.weather.provider.ecowitt.model.rtl433.Rtl433Factory;

import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import jakarta.json.JsonReaderFactory;
import jakarta.json.JsonValue;

/**
 * What a radio receiver of our own (an ESP32 with an SX1276) publishes of a WS90. The names are those of
 * rtl_433 but for the id, a hexadecimal text, and the battery in percent; a value the sensor has not
 * sent is missing.
 *
 * @param sensorId as the receiver writes it: {@code 00342b}
 * @param time     when the receiver heard it, or null while its clock is not set
 * @param test     made up by the receiver to try the way here; no measurement
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
record ReceiverTelegram(String sensorId, Instant time, boolean test, Reading reading) {

	/** Made once and up front: without a JSON provider this class fails, and not every telegram in silence. */
	private static final JsonReaderFactory JSON = Json.createReaderFactory(Map.of());

	/** @throws IllegalArgumentException for what is no telegram */
	static ReceiverTelegram read(String json) {
		try (JsonReader reader = JSON.createReader(new StringReader(json))) {
			JsonObject o = reader.readObject();
			String id = o.getString("id", "");
			if (!id.matches("[0-9A-Fa-f]{1,8}")) {
				throw new IllegalArgumentException("no sensor id");
			}
			Reading r = Rtl433Factory.eINSTANCE.createReading();
			r.setId(Long.parseLong(id, 16));
			number(o, "temperature_C", r::setTemperature);
			number(o, "humidity", r::setHumidity);
			number(o, "wind_avg_m_s", r::setWindAverage);
			number(o, "wind_max_m_s", r::setWindGust);
			number(o, "wind_dir_deg", r::setWindDirection);
			number(o, "uvi", r::setUvIndex);
			number(o, "light_lux", r::setIlluminance);
			number(o, "rain_mm", r::setRainTotal);
			number(o, "battery_pct", percent -> r.setBatteryOk(percent / 100));
			number(o, "battery_mV", mV -> r.setBatteryMilliVolts(mV.intValue()));
			number(o, "supercap_V", r::setSupercapVolts);
			number(o, "rssi", r::setRssi);
			return new ReceiverTelegram(id.toLowerCase(), time(o), isTest(o), r);
		} catch (JsonException | ClassCastException e) {
			throw new IllegalArgumentException("no telegram", e);
		}
	}

	private static void number(JsonObject o, String name, Consumer<Double> set) {
		JsonValue v = o.get(name);
		if (v instanceof JsonNumber n) {
			set.accept(n.doubleValue());
		}
	}

	/** Whatever stands there but false: rather lose a measurement than keep a made-up one. */
	private static boolean isTest(JsonObject o) {
		return o.containsKey("test") && !JsonValue.FALSE.equals(o.get("test"));
	}

	private static Instant time(JsonObject o) {
		try {
			String time = o.getString("time", "");
			return time.isEmpty() ? null : Instant.parse(time);
		} catch (DateTimeException e) {
			return null;
		}
	}

}
