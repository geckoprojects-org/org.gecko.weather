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

/**
 * A site cannot be the way it was asked for. The message is all that travels: it begins with one of the
 * words below, for a page to choose its own text by, then says it in English.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
public class SiteRefusedException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	/** The name is empty or too long. */
	public static final String NAME = "NAME";
	/** The coordinates are none. */
	public static final String POSITION = "POSITION";
	/** There is no such station. */
	public static final String STATION = "STATION";
	/** The site has as many further stations as allowed. */
	public static final String STATION_LIMIT = "STATION_LIMIT";
	/** No station is near enough to say anything about the place. */
	public static final String NOT_COVERED = "NOT_COVERED";
	/** The owner has as many sites as allowed. */
	public static final String LIMIT = "LIMIT";
	/** The server has just started and does not know the stations yet. */
	public static final String NOT_READY = "NOT_READY";

	public SiteRefusedException(String message) {
		super(message);
	}

	public static SiteRefusedException of(String reason, String text) {
		return new SiteRefusedException(reason + ": " + text);
	}

}
