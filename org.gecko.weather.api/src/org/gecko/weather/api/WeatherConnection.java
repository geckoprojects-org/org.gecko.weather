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

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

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
		/** The server was not reached or did not answer as it should; the stored state stands. */
		FAILED,
		/** The access is not accepted: ended at the server, or its secret is another one; the stored state stands. */
		REFUSED
	}

	State state();

	/**
	 * Asks whether the access is still accepted, unless that was just done: one ended at the server is else
	 * noticed with the next round only. An access that is accepted again is used at once.
	 *
	 * @param patience how long to wait for the answer; without it {@link #state()} changes a little later
	 * @return the state as it is then
	 */
	State check(Duration patience);

	/** When the server last answered as it should; empty if it never has. */
	Optional<Instant> lastContact();

	/** While the access is refused: when what is stored will be deleted. Empty if nothing is stored. */
	Optional<Instant> keptUntil();

	/** The connection's name; the ids of its sites are {@code <name>/<id at the server>}. */
	String name();

	/**
	 * Ends the connection and deletes every site it has stored, for good: when it returns they are gone,
	 * and a round still under way stores nothing any more.
	 */
	void purge();

}
