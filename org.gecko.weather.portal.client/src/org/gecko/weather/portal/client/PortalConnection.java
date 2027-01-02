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

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Flow;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.eclipse.fennec.services.client.DdsrClient;
import org.eclipse.fennec.services.client.ServiceProxyFactory;
import org.gecko.weather.api.WeatherConnection;
import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.portal.client.AccessCheck.Answer;
import org.gecko.weather.sites.SiteWeather;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.AttributeType;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * One connection to a weather server. It looks the contract up through the node the configuration
 * names ({@code client.target} and {@code proxies.target}, {@code (fennec.node=…)}) and not as an
 * imported service: with several connections those would stand side by side and nothing would say
 * whose is whose. What it fetches it puts into the repository, where everything else reads it; so the
 * last state is there while the server is away and after a restart.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Designate(ocd = PortalConnection.Config.class, factory = true)
@Component(name = PortalConnection.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = WeatherConnection.class, immediate = true)
public class PortalConnection implements WeatherConnection {

	static final String PID = "org.gecko.weather.portal.client";

	private static final Logger LOG = Logger.getLogger(PortalConnection.class.getName());

	@ObjectClassDefinition(name = "Gecko Weather connection", description = "Reads the sites of one access from a weather server")
	public @interface Config {
		@AttributeDefinition(description = "Name of this connection; the ids of its sites begin with it.")
		String connection();

		@AttributeDefinition(description = "Seconds between two rounds.")
		int intervalSeconds() default 300;

		@AttributeDefinition(description = "Whether the server is to announce new forecasts. Otherwise, and where it cannot, it is asked around the time the next is expected.")
		boolean announcements() default true;

		@AttributeDefinition(description = "Minutes after a forecast was expected until it is asked for although the server has not announced it.")
		int graceMinutes() default 30;

		@AttributeDefinition(description = "Token endpoint of the identity provider, where the access is checked. Empty: it is not.")
		String token_uri() default "";

		@AttributeDefinition(description = "The client id of the access, as the node has it.")
		String client_id() default "";

		@AttributeDefinition(description = "The secret of the access, as the node has it.", type = AttributeType.PASSWORD)
		String _client_secret() default "";
	}

	/** So often at most the access is checked because somebody looks; many may look at once. */
	static final Duration CHECK_PAUSE = Duration.ofSeconds(30);
	/** An identity provider counts refusals. */
	static final Duration REFUSED_PAUSE = Duration.ofMinutes(2);

	/** An announcement is followed by a round within this time: not everybody at the same moment. */
	static final Duration SPREAD = Duration.ofSeconds(20);

	private final DdsrClient client;
	private final ServiceProxyFactory proxies;
	private final String name;
	private final Fetch fetch;
	private final AccessCheck access;
	private final Clock clock;
	private final ScheduledExecutorService executor;
	/** Beside the rounds: one under way must not keep a person waiting. */
	private final ExecutorService checker;
	/** Guarded by {@code checker}, like the time after which the next is due. */
	private Future<?> check;
	private Instant nextCheck = Instant.MIN;
	private volatile Instant contact;
	/** Only touched by the executor's thread. */
	private SiteWeather server;
	private volatile State state = State.PENDING;
	private final boolean announcements;
	private final Duration grace;
	private final long spreadMillis;
	/** What the server has announced and no round has looked at; the lock of all about the stream. */
	private final Set<String> announced = new HashSet<>();
	private Announced stream;
	/** What was said last; the same again is not worth a line every few minutes. */
	private String said;

	@Activate
	public PortalConnection(@Reference(name = "client") DdsrClient client, @Reference(name = "proxies") ServiceProxyFactory proxies,
			@Reference WeatherRepository repository, @Reference WeatherDataSink sink, Config config) {
		this(client, proxies, repository, sink, config, Clock.systemUTC(), SPREAD);
	}

	PortalConnection(DdsrClient client, ServiceProxyFactory proxies, WeatherRepository repository, WeatherDataSink sink, Config config,
			Clock clock, Duration spread) {
		this.clock = clock;
		this.spreadMillis = spread.toMillis();
		this.announcements = config.announcements();
		this.grace = Duration.ofMinutes(Math.max(0, config.graceMinutes()));
		this.client = client;
		this.proxies = proxies;
		this.name = config.connection();
		if (name == null || name.isBlank() || name.contains("/")) {
			throw new IllegalArgumentException("A connection needs a name without '/': " + name);
		}
		fetch = new Fetch(name, repository, sink, clock);
		access = new AccessCheck(config.token_uri(), config.client_id(), config._client_secret());
		// a thread of its own: a remote call waits, and DS's activating thread is shared
		executor = Executors.newSingleThreadScheduledExecutor(r -> daemon(r, "weather-connection-" + name));
		checker = Executors.newSingleThreadExecutor(r -> daemon(r, "weather-access-" + name));
		executor.scheduleWithFixedDelay(this::round, 0, Math.max(1, config.intervalSeconds()), TimeUnit.SECONDS);
	}

	@Deactivate
	void deactivate() {
		unlisten();
		executor.shutdownNow();
		checker.shutdownNow();
		access.close();
	}

	private static Thread daemon(Runnable r, String name) {
		Thread t = new Thread(r, name);
		t.setDaemon(true);
		return t;
	}

	@Override
	public State state() {
		return state;
	}

	@Override
	public State check(Duration patience) {
		Future<?> running;
		synchronized (checker) {
			// the first round is on its way and begins with a check
			if (state != State.PENDING && !clock.instant().isBefore(nextCheck)) {
				nextCheck = clock.instant().plus(CHECK_PAUSE);
				try {
					check = checker.submit(this::look);
				} catch (RejectedExecutionException e) {
					// being replaced or removed
				}
			}
			running = check;
		}
		if (running != null && !patience.isZero()) {
			try {
				running.get(patience.toMillis(), TimeUnit.MILLISECONDS);
			} catch (TimeoutException | ExecutionException e) {
				// what was known before is the answer then
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
		return state;
	}

	private void look() {
		switch (access.ask()) {
		case REFUSED -> refused();
		case UNKNOWN -> state = State.FAILED;
		case ACCEPTED -> {
			if (state == State.REFUSED) {
				state = State.PENDING;
			}
			if (state != State.CONNECTED) {
				executor.execute(this::round);
			}
		}
		}
	}

	private void refused() {
		state = State.REFUSED;
		synchronized (checker) {
			nextCheck = clock.instant().plus(REFUSED_PAUSE);
		}
		fetch.refused();
		say(Level.WARNING, "the access is refused, the stored state stays", null);
	}

	/** After a restart the last time something new came; the server may have answered since. */
	@Override
	public Optional<Instant> lastContact() {
		return Optional.ofNullable(contact).or(() -> fetch.stored().stream().map(s -> s.getAttributes().get(Fetch.FETCHED_AT))
				.filter(Objects::nonNull).map(Instant::parse).max(Comparator.naturalOrder()));
	}

	@Override
	public Optional<Instant> keptUntil() {
		return state == State.REFUSED ? fetch.keptUntil() : Optional.empty();
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public void purge() {
		unlisten();
		executor.shutdownNow();
		fetch.purge();
	}

	private void round() {
		try {
			// a token still held would work for a while after the access has ended
			Answer answer = access.ask();
			if (answer == Answer.REFUSED) {
				forget();
				refused();
				int deleted = fetch.expire();
				if (deleted > 0) {
					say(Level.WARNING, "refused for " + Fetch.KEPT.toDays() + " days, " + deleted + " stored site(s) deleted", null);
				}
				return;
			}
			if (answer == Answer.ACCEPTED) {
				fetch.accepted();
			}
			if (server == null) {
				server = client.consumer().findFirst(SiteWeather.class.getSimpleName(), null)
						.map(found -> proxies.newProxy(SiteWeather.class, found)).orElse(null);
			}
			if (server == null) {
				state = State.FAILED;
				say(Level.WARNING, "no weather server at the registry", null);
				return;
			}
			synchronized (announced) {
				fetch.announced(stream != null && stream.stands ? grace : null);
				announced.forEach(fetch::look);
				announced.clear();
			}
			int fetched = fetch.run(server);
			contact = clock.instant();
			state = State.CONNECTED;
			if (fetched > 0) {
				said = null;
			}
			say(Level.INFO, fetched > 0 ? fetched + " new dataset(s)" : "up to date", null);
			listen();
		} catch (RuntimeException e) {
			// looked up anew next time; thrown out of here, there would be no next time
			forget();
			state = State.FAILED;
			say(Level.WARNING, "failed, the stored state stays: " + e, e);
		}
	}

	/** The server is looked up anew next time. */
	private void forget() {
		server = null;
		unlisten();
	}

	/** Opens the stream if there is none; tried every round, a server without one costs nothing. */
	private void listen() {
		Announced opened = new Announced();
		synchronized (announced) {
			if (!announcements || stream != null || executor.isShutdown()) {
				return;
			}
			stream = opened;
		}
		try {
			Flow.Publisher<String> changes = server.changes();
			if (changes == null) {
				opened.over(null);
			} else {
				changes.subscribe(opened);
			}
		} catch (RuntimeException e) {
			opened.over(e);
		}
	}

	private void unlisten() {
		Announced open;
		synchronized (announced) {
			open = stream;
			stream = null;
		}
		if (open != null) {
			open.cancel();
		}
	}

	/** One stream of announcements. Whatever comes of it, a round does the work. */
	private final class Announced implements Flow.Subscriber<String> {

		/** Guarded by {@code announced}, like the rest. */
		private Flow.Subscription subscription;
		private boolean cancelled;
		/** From the first value on nothing is missed. */
		private boolean stands;

		@Override
		public void onSubscribe(Flow.Subscription given) {
			synchronized (announced) {
				subscription = given;
				if (cancelled) {
					given.cancel();
					return;
				}
			}
			given.request(Long.MAX_VALUE);
		}

		@Override
		public void onNext(String siteId) {
			synchronized (announced) {
				if (stream != this) {
					return;
				}
				stands = true;
				boolean waiting = !announced.isEmpty();
				announced.add(siteId);
				if (waiting) {
					return;
				}
			}
			LOG.log(Level.FINE, "[" + name + "] the server announces new data");
			try {
				executor.schedule(PortalConnection.this::round, ThreadLocalRandom.current().nextLong(spreadMillis + 1), TimeUnit.MILLISECONDS);
			} catch (RejectedExecutionException e) {
				// being replaced or removed
			}
		}

		@Override
		public void onError(Throwable failure) {
			over(failure);
		}

		@Override
		public void onComplete() {
			over(null);
		}

		/** What was announced meanwhile is not known: everything is looked at with the next round, which opens another. */
		void over(Throwable failure) {
			synchronized (announced) {
				if (stream != this) {
					return;
				}
				stream = null;
				if (stands) {
					announced.add("");
				}
			}
			LOG.log(Level.FINE, "[" + name + "] nothing is announced for now", failure);
		}

		void cancel() {
			Flow.Subscription open;
			synchronized (announced) {
				cancelled = true;
				open = subscription;
			}
			if (open != null) {
				open.cancel();
			}
		}
	}

	/** From both threads. */
	private synchronized void say(Level level, String what, RuntimeException cause) {
		if (what.equals(said)) {
			return;
		}
		said = what;
		LOG.log(level, "[" + name + "] " + what + "; " + describe());
		LOG.log(Level.FINE, "[" + name + "] cause", cause);
	}

	private String describe() {
		try {
			String sites = fetch.stored().stream().filter(Site::isActive)
					.map(s -> s.getId() + " (fetched " + s.getAttributes().get(Fetch.FETCHED_AT) + ")").collect(Collectors.joining(", "));
			return sites.isEmpty() ? "no sites stored" : "stored: " + sites;
		} catch (RuntimeException e) {
			return "the repository cannot be read: " + e.getMessage();
		}
	}

}
