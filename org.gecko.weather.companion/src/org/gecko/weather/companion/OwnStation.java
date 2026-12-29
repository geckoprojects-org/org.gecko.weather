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
package org.gecko.weather.companion;

import java.lang.System.Logger;
import java.lang.System.Logger.Level;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Optional;

import org.gecko.weather.api.Geo;
import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.WeatherFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * The place of the companion's own station: a site of its own, there without any connection, so that its
 * measurements stay when a fetched site is replaced or goes.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
@Designate(ocd = OwnStation.Config.class)
@Component(name = OwnStation.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = OwnStation.class)
public class OwnStation {

	static final String PID = "org.gecko.weather.companion.station";
	/** No connection's name, and without the "/" the ids of fetched sites have. */
	static final String SITE = "station";
	/** Further away it is another place, and what was measured does not belong to it. */
	private static final double MOVED_METERS = 100;

	private static final Logger LOG = System.getLogger(OwnStation.class.getName());

	@ObjectClassDefinition(name = "Gecko Weather own station", description = "Where the companion's own station stands")
	public @interface Config {
		@AttributeDefinition(description = "The broker its measurements come from. Empty: there is no station.")
		String url() default "";

		@AttributeDefinition(description = "What the place is called.")
		String name() default "Eigene Wetterstation";

		@AttributeDefinition(description = "Decimal degrees north, 51.05 say.")
		String latitude() default "";

		@AttributeDefinition(description = "Decimal degrees east, 13.74 say.")
		String longitude() default "";

		@AttributeDefinition(description = "Whose days the measurements are counted in.")
		String timeZone() default "Europe/Berlin";
	}

	private final Site site;

	@Activate
	public OwnStation(@Reference WeatherRepository repository, Config config) {
		site = config.url().isBlank() ? null : site(config);
		repository.loadSite(SITE).filter(former -> site == null || moved(former, site)).ifPresent(former -> {
			LOG.log(Level.INFO, "The own station is {0}: its measurements are deleted", site == null ? "gone" : "at another place");
			repository.deleteSite(SITE);
		});
		if (site != null) {
			repository.saveSite(site);
		}
	}

	private static boolean moved(Site former, Site site) {
		return former.getPosition() == null || Geo.distanceMeters(former.getPosition(), site.getPosition()) > MOVED_METERS;
	}

	/** The station's site, or nothing where there is no station. */
	Optional<Site> site() {
		return Optional.ofNullable(site);
	}

	private static Site site(Config config) {
		Site site = WeatherFactory.eINSTANCE.createSite();
		GeoPosition position = WeatherFactory.eINSTANCE.createGeoPosition();
		try {
			position.setLatitude(degrees(config.latitude(), 90));
			position.setLongitude(degrees(config.longitude(), 180));
			site.setTimeZone(ZoneId.of(config.timeZone().strip()).getId());
		} catch (IllegalArgumentException | DateTimeException e) {
			LOG.log(Level.WARNING, "The own station needs its latitude and longitude in decimal degrees and a time zone; without them it is not shown");
			return null;
		}
		site.setId(SITE);
		site.setName(config.name().isBlank() ? "Eigene Wetterstation" : config.name().strip());
		site.setPosition(position);
		site.setActive(true);
		return site;
	}

	private static double degrees(String text, double max) {
		double value = Double.parseDouble(text.strip());
		if (!(Math.abs(value) <= max)) {
			throw new IllegalArgumentException(text);
		}
		return value;
	}

}
