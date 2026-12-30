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

import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.gecko.weather.api.Geo;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.StationBinding;

/**
 * The sites a caller sees: those of the shared connection and those of their own; {@code own} is empty
 * for a caller without a name.
 *
 * @author Mark Hoffmann
 * @since 30.12.2026
 */
record View(List<Site> shared, List<Site> own) {

	/** Two sites with the same station closer than this are one place. */
	static final double SAME_PLACE_METERS = 100;

	static View of(SiteRegistry registry, String owner) {
		List<Site> active = registry.list().stream().filter(Site::isActive).toList();
		return new View(of(Connections.SHARED, active), owner == null || owner.isBlank() ? List.of() : of(Connections.nameOf(owner), active));
	}

	Stream<Site> all() {
		return Stream.concat(own.stream(), shared.stream());
	}

	/** Every place once, under the name it has in the own connection. */
	Stream<Site> shown() {
		return Stream.concat(own.stream(), shared.stream().filter(s -> twin(s).isEmpty()));
	}

	Optional<Site> get(String siteId) {
		return all().filter(s -> s.getId().equals(siteId)).findFirst();
	}

	/** The same place in the other connection. */
	Optional<Site> twin(Site site) {
		return (own.contains(site) ? shared : own).stream().filter(other -> samePlace(site, other)).findFirst();
	}

	/** The shown site nearest to a place, no further than this. */
	Optional<Site> nearest(Site place, double meters) {
		return shown().filter(s -> distance(place, s) <= meters).min(Comparator.comparingDouble(s -> distance(place, s)));
	}

	static double distance(Site a, Site b) {
		return a.getPosition() == null || b.getPosition() == null ? Double.POSITIVE_INFINITY : Geo.distanceMeters(a.getPosition(), b.getPosition());
	}

	private static List<Site> of(String connection, List<Site> sites) {
		return sites.stream().filter(s -> s.getId().startsWith(connection + "/")).sorted(Comparator.comparing(Site::getId)).toList();
	}

	private static boolean samePlace(Site a, Site b) {
		return station(a).isPresent() && station(a).equals(station(b)) && distance(a, b) <= SAME_PLACE_METERS;
	}

	private static Optional<String> station(Site site) {
		return site.getBindings().stream().filter(b -> b.getRank() == 0).filter(StationBinding.class::isInstance)
				.map(StationBinding.class::cast).filter(b -> b.getStation() != null).map(b -> b.getStation().getId()).findFirst();
	}

}
