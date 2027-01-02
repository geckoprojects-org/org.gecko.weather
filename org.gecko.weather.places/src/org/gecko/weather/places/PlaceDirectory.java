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
package org.gecko.weather.places;

import java.util.List;

import org.gecko.weather.model.weather.Place;
import org.osgi.annotation.versioning.ProviderType;

/**
 * Finds places by name.
 *
 * @author Mark Hoffmann
 * @since 02.01.2027
 */
@ProviderType
public interface PlaceDirectory {

	/**
	 * Places whose name begins like this, best first: the very name before longer ones, then the more
	 * populous. Further words may be of the name or of the region, as in "Neustadt Sachsen". Case does not
	 * matter, and an umlaut may be written as its vowel, with or without an e.
	 *
	 * @param max at most this many
	 * @return empty if there is none, or for less than two letters
	 */
	List<Place> find(String text, int max);

}
