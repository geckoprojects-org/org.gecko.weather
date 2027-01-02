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
package org.gecko.weather.api.spi;

import org.osgi.annotation.versioning.ConsumerType;

/**
 * Whiteboard: hears that a source has said something new about a site, once it is stored. Called on
 * the thread that stored it, so it has to return quickly. Observations trickling in are not announced.
 *
 * @author Mark Hoffmann
 * @since 02.01.2027
 */
@ConsumerType
@FunctionalInterface
public interface NewDataListener {

	void newData(String siteId);

}
