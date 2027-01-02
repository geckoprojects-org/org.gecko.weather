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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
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
import java.util.concurrent.SubmissionPublisher;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import org.eclipse.fennec.services.client.DdsrClient;
import org.eclipse.fennec.services.client.ServiceProxyFactory;
import org.gecko.weather.api.WeatherConnection.State;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.WeatherFactory;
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
	private int interval = 3600;
	private boolean announcements = true;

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
	void whatTheServerAnnouncesIsLookedAtAtOnce() {
		SubmissionPublisher<String> changes = new SubmissionPublisher<>(Runnable::run, 8);
		when(server.changes()).thenReturn(changes);
		PortalConnection connection = stored();
		until(changes::hasSubscribers);
		verify(server, times(1)).datasets("home");

		changes.submit("");
		verify(server, timeout(5000).times(2)).datasets("home");
		changes.submit("home");
		verify(server, timeout(5000).times(3)).datasets("home");

		connection.deactivate();
		until(() -> !changes.hasSubscribers());
	}

	@Test
	void aStreamThatEndsIsOpenedAgainAndARefusedAccessClosesIt() {
		interval = 1;
		SubmissionPublisher<String> first = new SubmissionPublisher<>(Runnable::run, 8);
		SubmissionPublisher<String> second = new SubmissionPublisher<>(Runnable::run, 8);
		when(server.changes()).thenThrow(new IllegalStateException("an older server")).thenReturn(first, second);
		PortalConnection connection = connection("right");
		until(first::hasSubscribers);
		assertThat(connection.state()).as("without announcements nothing is missing").isEqualTo(State.CONNECTED);
		first.close();
		until(second::hasSubscribers);

		secret = "another";
		await(connection, State.REFUSED);
		until(() -> !second.hasSubscribers());
	}

	@Test
	void withoutAnnouncementsNoStreamIsOpened() {
		announcements = false;
		interval = 1;
		await(connection("right"), State.CONNECTED);
		rounds(2);
		verify(server, never()).changes();
	}

	private static void until(BooleanSupplier reached) {
		for (int i = 0; i < 500 && !reached.getAsBoolean(); i++) {
			pause();
		}
		assertThat(reached.getAsBoolean()).isTrue();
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

	@Test
	void whatIsStoredIsDeletedSevenDaysAfterTheFirstRefusal() {
		interval = 1;
		PortalConnection connection = stored();
		secret = "another";
		later(PortalConnection.CHECK_PAUSE);
		connection.check(LONG);
		Instant until = clock.instant().plus(Fetch.KEPT);
		assertThat(connection.keptUntil()).contains(until);

		later(Duration.ofDays(6));
		rounds(2);
		assertThat(sites()).containsExactly("default/home", "other/home", "station");
		assertThat(connection.keptUntil()).as("counted from the first one").contains(until);

		later(Duration.ofDays(1));
		rounds(2);
		assertThat(sites()).as("nothing of anybody else").containsExactly("other/home", "station");
		assertThat(connection.keptUntil()).isEmpty();
		assertThat(connection.state()).isEqualTo(State.REFUSED);

		secret = "right";
		await(connection, State.CONNECTED);
		assertThat(sites()).as("the access is still there").contains("default/home");
	}

	@Test
	void anAccessAcceptedInTimeEndsTheCountdown() {
		interval = 1;
		PortalConnection connection = stored();
		secret = "another";
		await(connection, State.REFUSED);
		later(Duration.ofDays(6));
		// the weather server itself is away: what counts is the access
		when(server.sites()).thenThrow(new IllegalStateException("away"));
		secret = "right";
		await(connection, State.FAILED);
		assertThat(connection.keptUntil()).isEmpty();
		later(Duration.ofDays(6));
		secret = "another";
		await(connection, State.REFUSED);
		rounds(2);
		assertThat(connection.keptUntil()).as("begins anew").contains(clock.instant().plus(Fetch.KEPT));
		assertThat(sites()).contains("default/home");
	}

	@Test
	void aServerThatIsAwayDeletesNothingHoweverLong() {
		interval = 1;
		PortalConnection connection = stored();
		broken = 502;
		later(Duration.ofDays(30));
		connection.check(LONG);
		rounds(2);
		assertThat(connection.keptUntil()).isEmpty();
		assertThat(sites()).contains("default/home");

		broken = 0;
		secret = "another";
		await(connection, State.REFUSED);
		rounds(1);
		broken = 502;
		later(Duration.ofDays(8));
		rounds(2);
		assertThat(sites()).as("refused before, but not now").contains("default/home");
	}

	@Test
	void theCountdownOutlastsARestartAndASecretThatIsWrongToo() {
		PortalConnection before = stored();
		secret = "another";
		later(PortalConnection.CHECK_PAUSE);
		before.check(LONG);
		Instant until = before.keptUntil().orElseThrow();
		before.deactivate();

		later(Duration.ofDays(4));
		PortalConnection after = connection("wrong");
		await(after, State.REFUSED);
		assertThat(after.keptUntil()).contains(until);
		after.deactivate();

		later(Duration.ofDays(4));
		await(connection("wrong"), State.REFUSED);
		for (int i = 0; i < 500 && sites().contains("default/home"); i++) {
			pause();
		}
		assertThat(sites()).doesNotContain("default/home");
	}

	/** A connection that has fetched a site, beside sites of others. */
	private PortalConnection stored() {
		XmiFolderRepository repository = new XmiFolderRepository(tmp);
		repository.saveSite(site("other/home"));
		repository.saveSite(site("station"));
		Site home = site("home");
		when(server.sites()).thenReturn(List.of(home));
		PortalConnection connection = connection("right");
		await(connection, State.CONNECTED);
		assertThat(sites()).contains("default/home");
		return connection;
	}

	private static Site site(String id) {
		Site site = WeatherFactory.eINSTANCE.createSite();
		site.setId(id);
		site.setActive(true);
		return site;
	}

	private List<String> sites() {
		return new XmiFolderRepository(tmp).loadSites().stream().map(Site::getId).sorted().toList();
	}

	/** Waits until so many more rounds have begun, and the one before them is over. */
	private void rounds(int count) {
		int until = asked.get() + count + 1;
		for (int i = 0; i < 800 && asked.get() < until; i++) {
			pause();
		}
		assertThat(asked.get()).isGreaterThanOrEqualTo(until);
	}

	private static void pause() {
		try {
			Thread.sleep(10);
		} catch (InterruptedException e) {
			throw new IllegalStateException(e);
		}
	}

	private PortalConnection connection(String secret) {
		PortalConnection.Config config = mock(PortalConnection.Config.class);
		when(config.connection()).thenReturn("default");
		when(config.intervalSeconds()).thenReturn(interval);
		when(config.announcements()).thenReturn(announcements);
		when(config.graceMinutes()).thenReturn(30);
		when(config.token_uri()).thenReturn("http://" + issuer.getAddress().getAddress().getHostAddress() + ":" + issuer.getAddress().getPort() + "/token");
		when(config.client_id()).thenReturn("access");
		when(config._client_secret()).thenReturn(secret);
		PortalConnection connection = new PortalConnection(client, proxies, new XmiFolderRepository(tmp), mock(WeatherDataSink.class), config, clock, Duration.ZERO);
		open.add(connection);
		return connection;
	}

	private void later(Duration time) {
		Instant then = clock.instant().plus(time);
		when(clock.instant()).thenReturn(then);
	}

	private static void await(PortalConnection connection, State state) {
		for (int i = 0; i < 500 && connection.state() != state; i++) {
			pause();
		}
		assertThat(connection.state()).isEqualTo(state);
	}

}
