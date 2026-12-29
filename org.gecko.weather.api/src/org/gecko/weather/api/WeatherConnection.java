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
package org.gecko.weather.api;

import org.osgi.annotation.versioning.ProviderType;

/**
 * A connection to another weather server that sites are fetched from, registered as a service by
 * whoever keeps it. Without one the sites are the framework's own.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@ProviderType
public interface WeatherConnection {

	/** How the last round went. */
	enum State {
		/** The server has not answered or failed yet. */
		PENDING,
		/** The server answered; the stored sites are what it has. */
		CONNECTED,
		/** The server was not reached, or it refused; the stored state stands. */
		FAILED
	}

	State state();

	/** The connection's name; the ids of its sites are {@code <name>/<id at the server>}. */
	String name();

	/**
	 * Ends the connection and deletes every site it has stored, for good: when it returns they are gone,
	 * and a round still under way stores nothing any more.
	 */
	void purge();

}
