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

import java.time.Instant;
import java.util.Optional;

import org.osgi.annotation.versioning.ProviderType;

/**
 * What stands between an own station and this process: a radio receiver that publishes to a broker. It says
 * where the way is interrupted when nothing arrives; what has been measured is in the station's report.
 *
 * @author Mark Hoffmann
 * @since 02.01.2027
 */
@ProviderType
public interface StationReceiver {

	/** Whether there is a connection to the broker. Without one, nothing else here is known to be true. */
	boolean isConnected();

	/** Whether the receiver has last said that it is there. That says nothing about the station. */
	boolean isOnline();

	/** When a telegram with made-up values last came, since the start. */
	Optional<Instant> lastTest();

}
