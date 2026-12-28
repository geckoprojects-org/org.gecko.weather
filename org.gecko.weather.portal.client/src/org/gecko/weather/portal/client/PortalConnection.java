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
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import org.eclipse.fennec.services.client.DdsrClient;
import org.eclipse.fennec.services.client.ServiceProxyFactory;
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
 * whose is whose.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Designate(ocd = PortalConnection.Config.class, factory = true)
@Component(name = PortalConnection.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = PortalConnection.class, immediate = true)
public class PortalConnection {

	static final String PID = "org.gecko.weather.portal.client";

	private static final Logger LOG = Logger.getLogger(PortalConnection.class.getName());

	@ObjectClassDefinition(name = "Gecko Weather connection", description = "Reads the sites of one access from a weather server")
	public @interface Config {
		@AttributeDefinition(description = "Name of this connection.")
		String connection();

		@AttributeDefinition(description = "Seconds between two rounds.")
		int intervalSeconds() default 300;
	}

	private final DdsrClient client;
	private final ServiceProxyFactory proxies;
	private final String name;
	private final Fetch fetch = new Fetch(Clock.systemUTC());
	private final ScheduledExecutorService executor;
	/** Only touched by the executor's thread. */
	private SiteWeather server;

	@Activate
	public PortalConnection(@Reference(name = "client") DdsrClient client, @Reference(name = "proxies") ServiceProxyFactory proxies,
			Config config) {
		this.client = client;
		this.proxies = proxies;
		this.name = config.connection();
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

	private void round() {
		try {
			if (server == null) {
				server = client.consumer().findFirst(SiteWeather.class.getSimpleName(), null)
						.map(found -> proxies.newProxy(SiteWeather.class, found)).orElse(null);
			}
			if (server == null) {
				LOG.info("[" + name + "] no weather server at the registry; " + describe());
				return;
			}
			int fetched = fetch.run(server);
			LOG.info("[" + name + "] " + fetched + " new dataset(s); " + describe());
		} catch (RuntimeException e) {
			// looked up anew next time; thrown out of here, there would be no next time
			server = null;
			LOG.log(Level.INFO, "[" + name + "] failed: " + e + "; " + describe());
		}
	}

	private String describe() {
		return fetch.held().isEmpty() ? "holds nothing"
				: "holds " + fetch.held().entrySet().stream().sorted(Map.Entry.comparingByKey())
						.map(e -> e.getKey() + " (" + e.getValue().datasets().stream()
								.map(d -> d.getProductId() + "@" + d.getStationId() + ": " + d.getValues().size() + " values of " + d.getIssuedAt())
								.collect(Collectors.joining(", ")) + "), fetched " + e.getValue().fetchedAt())
						.collect(Collectors.joining("; "));
	}

}
