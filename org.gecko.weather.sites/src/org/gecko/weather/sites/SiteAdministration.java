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
package org.gecko.weather.sites;

import java.util.List;

import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.Place;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.StationBinding;
import org.osgi.annotation.versioning.ProviderType;

import jakarta.annotation.security.RolesAllowed;

/**
 * What a person maintains on the weather server: their own sites. As with {@link SiteWeather}, whose
 * they are comes from the verified token and is no parameter, and a site of somebody else gets the
 * same answer as none.
 * <p>
 * Places are handed over as model objects, because those travel in the body of a request. Plain
 * arguments travel in its address, which gateways and proxies like to log.
 * <p>
 * A site does not move: its history belongs to the place. Other coordinates are another site.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@ProviderType
@RolesAllowed(SiteAdministration.ROLE)
public interface SiteAdministration {

	/** The role a caller needs. */
	String ROLE = "weather-user";

	/** How many sites one owner may have. */
	int MAX_SITES = 10;

	/** How many stations may stand beside the one a site rests on. */
	int MAX_ADDED_STATIONS = 2;

	/** The caller's sites, each with its station and then those added to it. */
	List<Site> sites();

	/**
	 * Places with a name like this, best first. Nobody outside the server is asked.
	 *
	 * @param wanted its name; further words may be of the region
	 * @param max    at most this many, twenty at the most
	 */
	List<Place> findPlaces(Place wanted, int max);

	/**
	 * Stations near this place with their distance, nearest first. Registers nothing.
	 *
	 * @param max at most this many, ten at the most
	 * @return empty if none is near enough
	 */
	List<StationBinding> propose(GeoPosition place, int max) throws SiteRefusedException;

	/**
	 * Registers a site. Its first forecast is there shortly after, not yet when this returns.
	 *
	 * @param wanted    its name and position; everything else in it is ignored
	 * @param stationId any station of the product; empty for the nearest
	 */
	Site create(Site wanted, String stationId) throws SiteRefusedException;

	Site rename(String siteId, String name) throws UnknownSiteException, SiteRefusedException;

	/** @param stationId empty for the nearest, also when that changes one day */
	Site assignStation(String siteId, String stationId) throws UnknownSiteException, SiteRefusedException;

	/**
	 * Shows a further station beside the one the site rests on, to compare the two. Does nothing if it is
	 * there already.
	 */
	Site addStation(String siteId, String stationId) throws UnknownSiteException, SiteRefusedException;

	/** Takes back {@link #addStation}. */
	Site dropStation(String siteId, String stationId) throws UnknownSiteException;

	/** Removes a site and everything stored for it. Irreversible. */
	void remove(String siteId) throws UnknownSiteException;

}
