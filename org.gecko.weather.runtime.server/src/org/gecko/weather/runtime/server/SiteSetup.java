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
package org.gecko.weather.runtime.server;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.gecko.weather.api.IngestControl;
import org.gecko.weather.api.IngestControl.IngestStatus;
import org.gecko.weather.api.SiteRegistration;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.tenant.Owners;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * Registers the site a server stands for from its configuration — a container has no shell to type
 * {@code weather:register} into. One factory configuration per site; without a {@code siteId} the
 * component does nothing.
 * <p>
 * A provider appears only once its station catalogue is loaded, and a site is bound to the products
 * present when it is registered. So this looks again every few seconds: a product whose ingest job
 * is new gets the site rebound, and its first run at once if the site was not bound to it before.
 * A site that is already registered keeps its position; a differing configuration is reported, not
 * applied, because the stored report belongs to the old place.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Designate(ocd = SiteSetup.Config.class, factory = true)
@Component(name = SiteSetup.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = {}, immediate = true)
public class SiteSetup {

	static final String PID = "org.gecko.weather.runtime.server.site";
	static final long INTERVAL_SECONDS = 5;

	private static final Logger LOG = Logger.getLogger(SiteSetup.class.getName());

	@ObjectClassDefinition(name = "Gecko Weather server site", description = "A site registered from configuration")
	public @interface Config {
		@AttributeDefinition(description = "Id of the site; empty registers nothing.")
		String siteId() default "";

		@AttributeDefinition(description = "Id of the user the site belongs to, as the tokens name them. Without one nobody sees the site.")
		String owner() default "";

		@AttributeDefinition(description = "Name of the site; the id when empty.")
		String name() default "";

		@AttributeDefinition(description = "WGS84, decimal degrees, north positive.")
		double latitude() default Double.NaN;

		@AttributeDefinition(description = "WGS84, decimal degrees, east positive.")
		double longitude() default Double.NaN;

		@AttributeDefinition(description = "Metres above mean sea level; NaN when unknown.")
		double elevation() default Double.NaN;
	}

	@Reference
	SiteRegistry sites;

	@Reference
	IngestControl ingest;

	private final Set<String> seen = new HashSet<>();
	private SiteRegistration registration;
	private ScheduledExecutorService executor;

	@Activate
	void activate(Config config) {
		if (config.siteId().isBlank()) {
			LOG.info("No site configured (siteId is empty); the server serves what its repository holds");
			return;
		}
		registration = registration(config);
		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "weather-site-setup");
			t.setDaemon(true);
			return t;
		});
		executor.scheduleWithFixedDelay(this::look, 0, INTERVAL_SECONDS, TimeUnit.SECONDS);
	}

	@Deactivate
	void deactivate() {
		if (executor != null) {
			executor.shutdownNow();
		}
	}

	static SiteRegistration registration(Config config) {
		if (Double.isNaN(config.latitude()) || Double.isNaN(config.longitude())) {
			throw new IllegalArgumentException("Site " + config.siteId() + " has no latitude or longitude");
		}
		String name = config.name().isBlank() ? config.siteId() : config.name();
		SiteRegistration r = SiteRegistration.of(name, config.latitude(), config.longitude()).withId(config.siteId());
		if (config.owner() != null && !config.owner().isBlank()) {
			r = r.withAttributes(Map.of(Owners.ATTRIBUTE, config.owner()));
		}
		return Double.isNaN(config.elevation()) ? r : r.withElevation(config.elevation());
	}

	private void look() {
		try {
			setUp(registration);
		} catch (RuntimeException e) {
			// thrown out of here, the executor would never look again
			LOG.log(Level.WARNING, "Site setup failed, trying again", e);
		}
	}

	void setUp(SiteRegistration wanted) {
		String id = wanted.id().orElseThrow();
		List<IngestStatus> fresh = ingest.status().stream().filter(s -> !seen.contains(key(s))).toList();
		Optional<Site> present = sites.get(id);
		if (present.isPresent() && fresh.isEmpty()) {
			return;
		}
		Set<String> boundBefore = present.map(SiteSetup::products).orElse(Set.of());
		Site site;
		if (present.isEmpty()) {
			site = sites.register(wanted);
			LOG.info(() -> "Registered site " + id);
		} else {
			if (seen.isEmpty()) {
				reportDifferences(present.get(), wanted);
			}
			site = sites.rebind(id);
		}
		Set<String> boundNow = products(site);
		for (IngestStatus s : fresh) {
			String product = key(s);
			if (boundNow.contains(product) && !boundBefore.contains(product)) {
				LOG.info(() -> "Site " + id + " bound to " + product + ", first run now");
				ingest.runNow(s.providerId(), s.productId());
			}
			seen.add(product);
		}
	}

	private static void reportDifferences(Site site, SiteRegistration wanted) {
		if (site.getPosition() != null && (site.getPosition().getLatitude() != wanted.latitude()
				|| site.getPosition().getLongitude() != wanted.longitude())) {
			LOG.warning("Site " + site.getId() + " is registered at another position than configured; the stored one stays. "
					+ "Use another site id for another place");
		}
		if (!Objects.equals(site.getAttributes().get(Owners.ATTRIBUTE), wanted.attributes().get(Owners.ATTRIBUTE))) {
			LOG.warning("Site " + site.getId() + " is registered with another owner than configured; the stored one stays");
		}
	}

	private static Set<String> products(Site site) {
		Set<String> products = new HashSet<>();
		site.getBindings().forEach(b -> products.add(b.getProviderId() + "/" + b.getProductId()));
		return products;
	}

	private static String key(IngestStatus s) {
		return s.providerId() + "/" + s.productId();
	}

}
