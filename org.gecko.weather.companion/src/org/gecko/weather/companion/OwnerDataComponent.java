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

import org.gecko.weather.sites.OwnerData;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * {@link OwnerData} at a companion: a person deleted at its portal has no connection and no choice here any more.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
@Component(property = {
		"service.exported.interfaces=org.gecko.weather.sites.OwnerData",
		"service.exported.configs=fennec.rest",
		"ddsr.provider.name=gecko-weather" })
public class OwnerDataComponent implements OwnerData {

	private final Connections connections;
	private final StationChoices choices;

	@Activate
	public OwnerDataComponent(@Reference Connections connections, @Reference StationChoices choices) {
		this.connections = connections;
		this.choices = choices;
	}

	@Override
	public void forget(String ownerId) {
		if (ownerId == null || ownerId.isBlank()) {
			throw new IllegalArgumentException("ownerId is required");
		}
		connections.disconnect(ownerId);
		choices.put(ownerId, null);
	}

}
