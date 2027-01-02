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
package org.gecko.weather.places.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.gecko.weather.model.weather.Place;
import org.gecko.weather.places.PlaceDirectory;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Against the list that is delivered. */
class PlaceDirectoryComponentTest {

	private static PlaceDirectory places;

	@BeforeAll
	static void read() throws IOException {
		try (InputStream list = Files.newInputStream(Path.of("data/places.tsv.gz"))) {
			places = new PlaceDirectoryComponent(list);
		}
	}

	@Test
	void aVillageIsFoundWithRegionAndPosition() {
		Place place = places.find("Löbichau", 5).getFirst();
		assertThat(place.getName()).isEqualTo("Löbichau");
		assertThat(place.getRegion()).isEqualTo("Altenburger Land, Thüringen");
		assertThat(place.getPosition().getLatitude()).isCloseTo(50.89, within(0.01));
		assertThat(place.getPosition().getLongitude()).isCloseTo(12.26, within(0.01));
	}

	@Test
	void anUmlautMayBeWrittenInEveryWay() {
		for (String text : List.of("löbichau", "LOEBICHAU", "lobichau", "Lo\u0308bichau", "  Löbich ")) {
			assertThat(names(text)).as(text).first().isEqualTo("Löbichau");
		}
		assertThat(names("Großebersdorf")).isEqualTo(names("grossebersdorf")).first().isEqualTo("Großebersdorf");
		assertThat(names("Neuenkirchen")).as("ue is not always ü").allMatch(n -> n.startsWith("Neuenkirchen"));
	}

	@Test
	void theVeryNameComesFirstThenTheLargerPlaces() {
		assertThat(names("Gera")).first().isEqualTo("Gera");
		assertThat(names("Leip")).first().isEqualTo("Leipzig");
		assertThat(names("München")).first().isEqualTo("München");
		assertThat(names("Köln")).first().isEqualTo("Köln");
		assertThat(names("Halle")).first().asString().startsWith("Halle");
	}

	@Test
	void theRegionTellsPlacesOfOneNameApart() {
		assertThat(places.find("Neustadt Sachsen", 20)).hasSizeGreaterThan(1).allMatch(p -> p.getRegion().contains("Sachsen"));
		assertThat(names("frankfurt oder")).first().isEqualTo("Frankfurt (Oder)");
	}

	@Test
	void whatIsNoNameFindsNothing() {
		for (String text : new String[] { null, "", " ", "L", "xyzzy", "51.05, 13.74", "-", "Gera Bayern Nirgends" }) {
			assertThat(places.find(text, 5)).as(text).isEmpty();
		}
		assertThat(places.find("Gera", 0)).isEmpty();
		assertThat(places.find("Neu", 7)).hasSize(7);
	}

	private static List<String> names(String text) {
		return places.find(text, 10).stream().map(Place::getName).toList();
	}

}
