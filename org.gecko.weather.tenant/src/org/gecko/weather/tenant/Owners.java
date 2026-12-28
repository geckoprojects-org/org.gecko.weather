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

import org.gecko.weather.model.weather.Site;

/**
 * Where a site says whose it is: an attribute stored with it, so that the two cannot get apart. A site
 * without one belongs to nobody and is shown to nobody.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
public final class Owners {

	/** The site attribute with the owner's id. Never handed out. */
	public static final String ATTRIBUTE = "tenant.owner";

	private Owners() {
	}

	static boolean owns(String owner, Site site) {
		return owner != null && !owner.isBlank() && owner.equals(site.getAttributes().get(ATTRIBUTE));
	}

}
