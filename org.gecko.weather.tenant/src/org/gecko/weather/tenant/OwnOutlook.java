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
package org.gecko.weather.tenant;

import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.outlook.model.outlook.Outlook;
import org.gecko.weather.outlook.model.outlook.SiteDirectory;
import org.gecko.weather.sites.SiteAdministration;
import org.osgi.annotation.versioning.ProviderType;

import jakarta.annotation.security.RolesAllowed;

/**
 * The weather page of a person signed in: like {@code WeatherOutlook}, for the sites of the caller and
 * no others. Beside {@code SiteWeather}, which hands an access the datasets as they are.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@ProviderType
@RolesAllowed(SiteAdministration.ROLE)
public interface OwnOutlook {

	/** The caller's active sites. */
	SiteDirectory sites();

	/**
	 * The coming hours and days at one site; without any while its first forecast is on the way.
	 *
	 * @throws UnknownSiteException if the caller has no such site
	 */
	Outlook outlook(String siteId) throws UnknownSiteException;

}
