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

import java.io.IOException;
import java.io.InputStream;
import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyStore;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import javax.net.ssl.KeyManagerFactory;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManagerFactory;

import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken;
import org.eclipse.paho.client.mqttv3.MqttCallback;
import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttException;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

/**
 * A subscription that is kept: looked after every few seconds, and connected anew when it is gone. The
 * certificates are read for each connection, so that renewed ones are taken without a restart.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
class MqttLink {

	private static final Logger LOG = System.getLogger(MqttLink.class.getName());
	private static final int RETRY_SECONDS = 5;
	private static final int CONNECT_SECONDS = 10;

	interface Receiver {
		void received(String topic, byte[] payload, boolean retained);
	}

	/** Paths and passwords of PKCS12 files; empty for none. */
	record Stores(String keystore, String keystorePassword, String truststore, String truststorePassword) {
		@Override
		public String toString() {
			return keystore + ", " + truststore;
		}
	}

	private final String url;
	private final Stores stores;
	private final String[] topics;
	private final Receiver receiver;
	private final ScheduledExecutorService executor;
	/** Only set by the executor's thread. */
	private volatile MqttClient client;
	private String said = "";

	MqttLink(String url, Stores stores, String[] topics, Receiver receiver) {
		this.url = url;
		this.stores = stores;
		this.topics = topics;
		this.receiver = receiver;
		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "weather-station-mqtt");
			t.setDaemon(true);
			return t;
		});
		executor.scheduleWithFixedDelay(this::look, 0, RETRY_SECONDS, TimeUnit.SECONDS);
	}

	boolean isConnected() {
		MqttClient current = client;
		return current != null && current.isConnected();
	}

	void close() {
		executor.execute(this::drop);
		executor.shutdown();
	}

	private void look() {
		if (client != null && client.isConnected()) {
			return;
		}
		drop();
		try {
			connect();
			say(Level.INFO, "connected to " + url);
		} catch (MqttException | IOException | GeneralSecurityException | RuntimeException e) {
			drop();
			Throwable cause = e.getCause() == null ? e : e.getCause();
			say(Level.WARNING, "no connection to " + url + ", trying again: " + cause);
		}
	}

	private void connect() throws MqttException, IOException, GeneralSecurityException {
		MqttConnectOptions options = new MqttConnectOptions();
		options.setMqttVersion(MqttConnectOptions.MQTT_VERSION_3_1_1);
		options.setCleanSession(true);
		options.setConnectionTimeout(CONNECT_SECONDS);
		options.setKeepAliveInterval(30);
		if (url.startsWith("ssl://")) {
			options.setSocketFactory(sockets());
			options.setHttpsHostnameVerificationEnabled(true);
		}
		client = new MqttClient(url, "weather-" + UUID.randomUUID(), new MemoryPersistence());
		client.setTimeToWait(TimeUnit.SECONDS.toMillis(2L * CONNECT_SECONDS));
		client.setCallback(new MqttCallback() {

			@Override
			public void messageArrived(String topic, MqttMessage message) {
				try {
					receiver.received(topic, message.getPayload(), message.isRetained());
				} catch (RuntimeException e) {
					// thrown on, it would end the connection
					LOG.log(Level.WARNING, "[station] a telegram was not kept", e);
				}
			}

			@Override
			public void connectionLost(Throwable cause) {
				// the next look finds it gone
			}

			@Override
			public void deliveryComplete(IMqttDeliveryToken token) {
				// nothing is sent
			}
		});
		client.connect(options);
		client.subscribe(topics, new int[topics.length]);
	}

	private void drop() {
		if (client == null) {
			return;
		}
		try {
			if (client.isConnected()) {
				client.disconnect(1000);
			}
			client.close(true);
		} catch (MqttException e) {
			LOG.log(Level.DEBUG, "[station] closing: {0}", e.toString());
		}
		client = null;
	}

	private void say(Level level, String what) {
		if (!what.equals(said)) {
			said = what;
			LOG.log(level, "[station] " + what);
		}
	}

	private SSLSocketFactory sockets() throws IOException, GeneralSecurityException {
		KeyManagerFactory keys = null;
		if (!stores.keystore().isBlank()) {
			keys = KeyManagerFactory.getInstance(KeyManagerFactory.getDefaultAlgorithm());
			keys.init(load(stores.keystore(), stores.keystorePassword()), stores.keystorePassword().toCharArray());
		}
		TrustManagerFactory trust = null;
		if (!stores.truststore().isBlank()) {
			trust = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
			trust.init(load(stores.truststore(), stores.truststorePassword()));
		}
		SSLContext context = SSLContext.getInstance("TLS");
		context.init(keys == null ? null : keys.getKeyManagers(), trust == null ? null : trust.getTrustManagers(), null);
		return context.getSocketFactory();
	}

	private static KeyStore load(String file, String password) throws IOException, GeneralSecurityException {
		KeyStore store = KeyStore.getInstance("PKCS12");
		try (InputStream in = Files.newInputStream(Path.of(file))) {
			store.load(in, password.toCharArray());
		}
		return store;
	}

}
