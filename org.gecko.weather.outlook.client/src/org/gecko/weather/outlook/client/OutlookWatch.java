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
package org.gecko.weather.outlook.client;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import org.gecko.weather.outlook.WeatherOutlook;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.component.annotations.ReferencePolicyOption;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * Asks a {@link WeatherOutlook} for one site at an interval and keeps the last answer. The service is
 * an ordinary optional reference; that it comes from another framework shows only in that a call may
 * fail at any time — the import stays when the server's machine is gone. A failed call therefore
 * never discards what is held, and the state says how old it is.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Designate(ocd = OutlookWatch.Config.class)
@Component(name = OutlookWatch.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = OutlookWatch.class, immediate = true)
public class OutlookWatch {

	static final String PID = "org.gecko.weather.outlook.client";

	private static final Logger LOG = Logger.getLogger(OutlookWatch.class.getName());

	@ObjectClassDefinition(name = "Gecko Weather outlook client", description = "Fetches a site's outlook and keeps the last one")
	public @interface Config {
		@AttributeDefinition(description = "The site to ask for; required.")
		String siteId();

		@AttributeDefinition(description = "Seconds between two calls.")
		int intervalSeconds() default 60;
	}

	/** What is held: the last outlook and when it arrived. */
	record Held(Outlook outlook, Instant fetchedAt) {
	}

	@Reference(cardinality = ReferenceCardinality.OPTIONAL, policy = ReferencePolicy.DYNAMIC, policyOption = ReferencePolicyOption.GREEDY)
	volatile WeatherOutlook service;

	private final Clock clock;
	private String siteId;
	private volatile Held held;
	private volatile boolean fresh;
	private ScheduledExecutorService executor;

	public OutlookWatch() {
		this(Clock.systemUTC());
	}

	OutlookWatch(Clock clock) {
		this.clock = clock;
	}

	@Activate
	void activate(Config config) {
		if (config.siteId() == null || config.siteId().isBlank()) {
			throw new IllegalArgumentException("siteId is required");
		}
		siteId = config.siteId();
		// a thread of its own: a remote call waits, and DS's activating thread is shared
		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "weather-outlook-client");
			t.setDaemon(true);
			return t;
		});
		executor.scheduleWithFixedDelay(() -> LOG.info(fetch(siteId)), 0, Math.max(1, config.intervalSeconds()), TimeUnit.SECONDS);
	}

	@Deactivate
	void deactivate() {
		executor.shutdownNow();
	}

	/** One attempt; returns the state in words, never throws. */
	String fetch(String site) {
		WeatherOutlook current = service;
		if (current == null) {
			fresh = false;
			return "No WeatherOutlook present; " + describeHeld();
		}
		try {
			Outlook outlook = current.outlook(site);
			if (outlook == null) {
				fresh = false;
				return "Empty answer for " + site + "; " + describeHeld();
			}
			held = new Held(outlook, clock.instant());
			fresh = true;
			return "Fetched " + describeHeld();
		} catch (RuntimeException e) {
			fresh = false;
			return "Call failed (" + e + "); " + describeHeld();
		}
	}

	/** The last outlook that arrived, however old. */
	Optional<Held> held() {
		return Optional.ofNullable(held);
	}

	/** Whether the last attempt succeeded. */
	boolean fresh() {
		return fresh;
	}

	private String describeHeld() {
		Held h = held;
		if (h == null) {
			return "nothing held yet";
		}
		Outlook o = h.outlook();
		String now = o.getHours().stream().filter(hour -> hour.isSetTemperature() && !hour.getTime().toInstant().isBefore(clock.instant().truncatedTo(ChronoUnit.HOURS)))
				.findFirst().map(hour -> ", " + hour.getTemperature() + " °C at " + hour.getTime().toInstant()).orElse("");
		return "outlook of " + o.getSiteId() + " with " + o.getHours().size() + " hours and " + o.getDays().size() + " days" + now
				+ ", held for " + Duration.between(h.fetchedAt(), clock.instant()).toSeconds() + " s";
	}

}
