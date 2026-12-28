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

/**
 * Whose sites the current call may see. The one place that knows how a caller is told.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
public interface Caller {

	/**
	 * The owner the current call acts for, never blank.
	 *
	 * @throws SecurityException if the call carries no verified identity
	 */
	String owner();

}
