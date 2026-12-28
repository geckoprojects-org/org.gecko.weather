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

import org.osgi.annotation.versioning.ProviderType;

import jakarta.annotation.security.RolesAllowed;

/**
 * For the portal, when it has deleted a user: everything the weather server keeps for them goes. The
 * operation is the portal's and the same for every app that keeps data of users.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@ProviderType
@RolesAllowed(OwnerData.ROLE)
public interface OwnerData {

	/** The role of the portal's own account, which nobody can be given. */
	String ROLE = "owner-data-eraser";

	/**
	 * Removes the owner's sites, their stations, forecasts and archives. When it returns, they are gone
	 * from the disk. An owner without any is no error, and it may be called again at any time; after a
	 * failure it has to be.
	 *
	 * @param ownerId the immutable id of the user, as tokens carry it in {@code portal_owner}
	 */
	void forget(String ownerId);

}
