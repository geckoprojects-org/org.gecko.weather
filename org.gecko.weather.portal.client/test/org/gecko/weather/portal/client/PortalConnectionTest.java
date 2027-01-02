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
package org.gecko.weather.portal.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.fennec.services.client.DdsrClient;
import org.eclipse.fennec.services.client.ServiceProxyFactory;
import org.gecko.weather.api.WeatherConnection.State;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.repository.file.XmiFolderRepository;
import org.gecko.weather.sites.SiteWeather;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.sun.net.httpserver.HttpServer;

/** Against a made-up identity provider on a real port. */
class PortalConnectionTest {

	private static final Instant NINE = Instant.parse("2027-01-02T09:00:00Z");
	private static final Duration LONG = Duration.ofSeconds(10);

	@TempDir
	Path tmp;

	private final DdsrClient client = mock(DdsrClient.class, RETURNS_DEEP_STUBS);
	private final ServiceProxyFactory proxies = mock(ServiceProxyFactory.class);
	private final SiteWeather server = mock(SiteWeather.class);
	private final Clock clock = mock(Clock.class);
	private final AtomicInteger asked = new AtomicInteger();
	private final List<PortalConnection> open = new ArrayList<>();
	private HttpServer issuer;
	private volatile String secret = "right";
	private volatile int broken;

	@BeforeEach
	void setUp() throws IOException {
		when(clock.instant()).thenReturn(NINE);
		when(clock.getZone()).thenReturn(ZoneOffset.UTC);
		when(client.consumer().findFirst(eq("SiteWeather"), any())).thenReturn(Optional.of(mock()));
		when(proxies.newProxy(eq(SiteWeather.class), any())).thenReturn(server);
		issuer = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
		issuer.createContext("/token", exchange -> {
			asked.incrementAndGet();
			String expected = "Basic " + Base64.getEncoder().encodeToString(("access:" + secret).getBytes(StandardCharsets.UTF_8));
			boolean known = expected.equals(exchange.getRequestHeaders().getFirst("Authorization"));
			byte[] body = (broken != 0 ? "<html>" : known ? "{\"access_token\":\"t\"}" : "{\"error\":\"invalid_client\"}").getBytes(StandardCharsets.UTF_8);
			exchange.sendResponseHeaders(broken != 0 ? broken : known ? 200 : 401, body.length);
			exchange.getResponseBody().write(body);
			exchange.close();
		});
		issuer.start();
	}

	@AfterEach
	void tearDown() {
		open.forEach(PortalConnection::deactivate);
		issuer.stop(0);
	}

	@Test
	void anAccessThatEndsIsNoticedByLookingAndOneThatIsBackIsUsedAtOnce() {
		PortalConnection connection = connection("right");
		await(connection, State.CONNECTED);
		assertThat(connection.lastContact()).contains(NINE);
		assertThat(connection.check(LONG)).isEqualTo(State.CONNECTED);

		secret = "another";
		later(PortalConnection.CHECK_PAUSE);
		assertThat(connection.check(LONG)).isEqualTo(State.REFUSED);
		assertThat(connection.lastContact()).as("when it still worked").contains(NINE);

		secret = "right";
		later(PortalConnection.REFUSED_PAUSE);
		connection.check(LONG);
		await(connection, State.CONNECTED);
		assertThat(connection.lastContact()).contains(clock.instant());
	}

	@Test
	void aWrongSecretIsRefusedFromTheStartAndTheRightOneWorks() {
		await(connection("wrong"), State.REFUSED);
		await(connection("right"), State.CONNECTED);
	}

	@Test
	void whatIsNotReachedOrSaysNothingAboutTheAccessHasNotRefusedIt() {
		PortalConnection connection = connection("right");
		await(connection, State.CONNECTED);
		for (int status : new int[] { 401, 404, 502 }) {
			broken = status;
			later(PortalConnection.CHECK_PAUSE);
			assertThat(connection.check(LONG)).as("a gateway's " + status).isEqualTo(State.FAILED);
		}
		broken = 0;
		later(PortalConnection.CHECK_PAUSE);
		connection.check(LONG);
		await(connection, State.CONNECTED);

		issuer.stop(0);
		later(PortalConnection.CHECK_PAUSE);
		assertThat(connection.check(LONG)).isEqualTo(State.FAILED);
	}

	@Test
	void aServerThatIsAwayIsNoRefusal() {
		when(server.sites()).thenThrow(new IllegalStateException("away"));
		await(connection("right"), State.FAILED);
	}

	@Test
	void howeverManyLookTheIdentityProviderIsAskedRarely() {
		PortalConnection connection = connection("right");
		await(connection, State.CONNECTED);
		secret = "another";
		int before = asked.get();
		for (int i = 0; i < 20; i++) {
			connection.check(LONG);
		}
		assertThat(connection.state()).isEqualTo(State.REFUSED);
		later(PortalConnection.CHECK_PAUSE);
		connection.check(LONG);
		assertThat(asked.get() - before).as("a refusal is not repeated so soon").isEqualTo(1);
	}

	private PortalConnection connection(String secret) {
		PortalConnection.Config config = mock(PortalConnection.Config.class);
		when(config.connection()).thenReturn("default");
		when(config.intervalSeconds()).thenReturn(3600);
		when(config.token_uri()).thenReturn("http://" + issuer.getAddress().getAddress().getHostAddress() + ":" + issuer.getAddress().getPort() + "/token");
		when(config.client_id()).thenReturn("access");
		when(config._client_secret()).thenReturn(secret);
		PortalConnection connection = new PortalConnection(client, proxies, new XmiFolderRepository(tmp), mock(WeatherDataSink.class), config, clock);
		open.add(connection);
		return connection;
	}

	private void later(Duration time) {
		Instant then = clock.instant().plus(time);
		when(clock.instant()).thenReturn(then);
	}

	private static void await(PortalConnection connection, State state) {
		for (int i = 0; i < 500 && connection.state() != state; i++) {
			try {
				Thread.sleep(10);
			} catch (InterruptedException e) {
				throw new IllegalStateException(e);
			}
		}
		assertThat(connection.state()).isEqualTo(state);
	}

}
