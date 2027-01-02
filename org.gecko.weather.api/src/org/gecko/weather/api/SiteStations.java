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

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.gecko.weather.model.weather.BindingOrigin;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceBinding;
import org.gecko.weather.model.weather.StationBinding;

/**
 * Which of a site's bound stations are shown. More are bound than that: the nearest few, in case one of
 * them is needed.
 *
 * @author Mark Hoffmann
 * @since 02.01.2027
 */
public final class SiteStations {

	private SiteStations() {
	}

	/** The station of the product the site rests on, then those added by hand; each once. */
	public static List<StationBinding> shown(Site site, String providerId, String productId) {
		Set<String> ids = new HashSet<>();
		return site.getBindings().stream().filter(StationBinding.class::isInstance).map(StationBinding.class::cast)
				.filter(b -> b.getStation() != null && providerId.equals(b.getProviderId()) && productId.equals(b.getProductId()))
				.filter(b -> b.getRank() == 0 || isAdded(b)).sorted(Comparator.comparingInt(SourceBinding::getRank))
				.filter(b -> ids.add(b.getStation().getId())).toList();
	}

	/** Added by hand beside the station the site rests on, and not that one itself. */
	public static boolean isAdded(SourceBinding binding) {
		return binding.getRank() > 0 && binding.getOrigin() == BindingOrigin.MANUAL;
	}

}
