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

import org.gecko.weather.api.UnknownSiteException;
import org.osgi.annotation.versioning.ProviderType;

/**
 * At which site a person sees the measurements of the companion's own station. Each person says so for
 * themselves, and nobody else sees anything change: who asks comes from the login, never from an argument.
 * <p>
 * Where the station stands at the moment is part of the site directory.
 *
 * @author Mark Hoffmann
 * @since 30.12.2026
 */
@ProviderType
public interface StationSite {

	/**
	 * @param siteId one of the sites the caller sees, however far from the station; {@code station} for a
	 *               place of its own; empty for the site around the station, as without a choice
	 * @throws UnknownSiteException if the caller sees no such site
	 */
	void assign(String siteId) throws UnknownSiteException;

}
