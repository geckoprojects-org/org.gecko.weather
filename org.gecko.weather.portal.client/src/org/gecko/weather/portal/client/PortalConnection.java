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
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.eclipse.fennec.services.client.DdsrClient;
import org.eclipse.fennec.services.client.ServiceProxyFactory;
import org.gecko.weather.api.WeatherConnection;
import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.api.spi.WeatherDataSink;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.sites.SiteWeather;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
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
	}

	private final DdsrClient client;
	private final ServiceProxyFactory proxies;
	private final String name;
	private final Fetch fetch;
	private final ScheduledExecutorService executor;
	/** Only touched by the executor's thread. */
	private SiteWeather server;
	private volatile State state = State.PENDING;
	/** What was said last; the same again is not worth a line every few minutes. */
	private String said;

	@Activate
	public PortalConnection(@Reference(name = "client") DdsrClient client, @Reference(name = "proxies") ServiceProxyFactory proxies,
			@Reference WeatherRepository repository, @Reference WeatherDataSink sink, Config config) {
		this.client = client;
		this.proxies = proxies;
		this.name = config.connection();
		if (name == null || name.isBlank() || name.contains("/")) {
			throw new IllegalArgumentException("A connection needs a name without '/': " + name);
		}
		fetch = new Fetch(name, repository, sink, Clock.systemUTC());
		// a thread of its own: a remote call waits, and DS's activating thread is shared
		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "weather-connection-" + name);
			t.setDaemon(true);
			return t;
		});
		executor.scheduleWithFixedDelay(this::round, 0, Math.max(1, config.intervalSeconds()), TimeUnit.SECONDS);
	}

	@Deactivate
	void deactivate() {
		executor.shutdownNow();
	}

	@Override
	public State state() {
		return state;
	}

	@Override
	public String name() {
		return name;
	}

	@Override
	public void purge() {
		executor.shutdownNow();
		fetch.purge();
	}

	private void round() {
		try {
			if (server == null) {
				server = client.consumer().findFirst(SiteWeather.class.getSimpleName(), null)
						.map(found -> proxies.newProxy(SiteWeather.class, found)).orElse(null);
			}
			if (server == null) {
				state = State.FAILED;
				say(Level.WARNING, "no weather server at the registry", null);
				return;
			}
			int fetched = fetch.run(server);
			state = State.CONNECTED;
			if (fetched > 0) {
				said = null;
			}
			say(Level.INFO, fetched > 0 ? fetched + " new dataset(s)" : "up to date", null);
		} catch (RuntimeException e) {
			// looked up anew next time; thrown out of here, there would be no next time
			server = null;
			state = State.FAILED;
			say(Level.WARNING, "failed, the stored state stays: " + e, e);
		}
	}

	private void say(Level level, String what, RuntimeException cause) {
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
