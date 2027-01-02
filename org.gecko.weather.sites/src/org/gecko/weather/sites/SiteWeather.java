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
import java.util.concurrent.Flow;

import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceDataset;
import org.osgi.annotation.versioning.ProviderType;

import jakarta.annotation.security.RolesAllowed;

/**
 * What a companion reads from the weather server: the sites of the caller's owner and what the sources
 * say about them. Whose sites those are comes from the verified token and is no parameter. A site of
 * somebody else and one that does not exist get the same answer.
 * <p>
 * A report is too large for one answer, so it comes in parts: the headers first, then only the
 * datasets the caller does not have yet. When to look again, {@link #changes} says.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@ProviderType
@RolesAllowed(SiteWeather.ROLE)
public interface SiteWeather {

	/** The role a caller needs. */
	String ROLE = "weather-reader";

	/** The owner's active sites, each with its station and those its owner has added, and no other. */
	List<Site> sites();

	/**
	 * What there is for one site: datasets with their header and without values. Computed data is not
	 * among it.
	 *
	 * @throws UnknownSiteException if the owner has no such site
	 */
	List<SourceDataset> datasets(String siteId) throws UnknownSiteException;

	/**
	 * One dataset in the short form of {@link ShortForm}; {@link ShortForm#restore} makes it whole.
	 *
	 * @param stationId as in the header; {@code null} for a product without stations
	 * @return {@code null} if there is no such dataset (any more)
	 * @throws UnknownSiteException if the owner has no such site
	 */
	SourceDataset dataset(String siteId, String providerId, String productId, String stationId) throws UnknownSiteException;

	/**
	 * The id of each of the owner's sites that there is new data for, as it comes in. An empty
	 * value says to look at everything: the first one, from which on nothing is missed, and one whenever
	 * the owner has changed the sites themselves. The same
	 * id may come several times for one issue, and the stream ends now and then; the caller opens another.
	 */
	Flow.Publisher<String> changes();

}
