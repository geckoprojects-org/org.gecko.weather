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
package org.gecko.weather.outlook.internal;

import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.WeatherConnection;
import org.gecko.weather.api.WeatherConnection.State;
import org.gecko.weather.api.WeatherService;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.outlook.Outlooks;
import org.gecko.weather.outlook.WeatherOutlook;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * {@link WeatherOutlook} over the weather service, exported as a remote service: the two
 * {@code service.exported.*} properties make the Remote Service Admin of Fennec Services derive the
 * contract from the interface, serve it over REST and announce it to the DDSR broker. Configuration
 * is required, so that a launch without the remote role does not export anything.
 *
 * @author Mark Hoffmann
 * @since 04.10.2026
 */
@Designate(ocd = WeatherOutlookComponent.Config.class)
@Component(configurationPolicy = ConfigurationPolicy.REQUIRE, property = {
		"service.exported.interfaces=*",
		"service.exported.configs=fennec.rest",
		"ddsr.provider.name=gecko-weather" })
public class WeatherOutlookComponent implements WeatherOutlook {

	@ObjectClassDefinition(name = "Gecko Weather outlook", description = "The weather page's view of a site as the remote service WeatherOutlook")
	public @interface Config {
		@AttributeDefinition(description = "Hours from the current full hour on.")
		int hours() default 24;

		@AttributeDefinition(description = "Days from tomorrow on.")
		int days() default 7;

		@AttributeDefinition(description = "Hours before the current full hour the outlook starts with: the look-back in which an own station's measurements stand beside the forecast. Without measurements there is none.")
		int pastHours() default 6;

		@AttributeDefinition(description = "Time zone for a site that names none.")
		String defaultTimeZone() default "Europe/Berlin";
	}

	@Reference
	private WeatherService weather;

	@Reference
	private SiteRegistry registry;

	/** Where the sites come from, when they are fetched from another server. */
	@Reference(cardinality = ReferenceCardinality.MULTIPLE, policy = ReferencePolicy.DYNAMIC)
	volatile List<WeatherConnection> connections;

	/** Holds the export until the outlook model is registered with Fennec EMF. */
	@Reference
	private OutlookFactory factory;

	private Outlooks outlooks;

	@Activate
	void activate(Config config) {
		outlooks = new Outlooks(config.hours(), config.days(), config.pastHours(), ZoneId.of(config.defaultTimeZone()), Clock.systemUTC());
	}

	@Override
	public SiteDirectory sites() {
		SiteDirectory directory = outlooks.directory(registry.list());
		connection(connections).map(State::name).ifPresent(directory::setConnection);
		return directory;
	}

	/** The state that needs attention most: one connection that failed explains a missing site. */
	static Optional<State> connection(List<WeatherConnection> connections) {
		List<State> states = connections.stream().map(WeatherConnection::state).toList();
		return Stream.of(State.REFUSED, State.FAILED, State.PENDING, State.CONNECTED).filter(states::contains).findFirst();
	}

	@Override
	public Outlook outlook(String siteId) {
		Site site = registry.get(siteId).orElseThrow(() -> new UnknownSiteException(siteId));
		return outlooks.outlook(site, weather.report(siteId));
	}
}
