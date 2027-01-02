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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;

import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.Place;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.places.PlaceDirectory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;

/**
 * {@link PlaceDirectory} over the list in the bundle, in memory.
 *
 * @author Mark Hoffmann
 * @since 02.01.2027
 */
@Component
public class PlaceDirectoryComponent implements PlaceDirectory {

	private static final String LIST = "/places.tsv.gz";
	private static final int MIN_LETTERS = 2;
	private static final int RANKS = 3;
	private static final Pattern OTHER = Pattern.compile("[^\\p{L}\\p{N}]+");

	/** The most populous first, which the order of the answers rests on. */
	private final List<Entry> entries;

	@Activate
	public PlaceDirectoryComponent() {
		this(PlaceDirectoryComponent.class.getResourceAsStream(LIST));
	}

	PlaceDirectoryComponent(InputStream list) {
		try (BufferedReader lines = new BufferedReader(new InputStreamReader(new GZIPInputStream(list), StandardCharsets.UTF_8))) {
			entries = lines.lines().map(Entry::of).toList();
		} catch (IOException e) {
			throw new UncheckedIOException("The list of places cannot be read", e);
		}
	}

	@Override
	public List<Place> find(String text, int max) {
		Query query = Query.of(text == null ? "" : text);
		if (max < 1 || query.first().length() < MIN_LETTERS) {
			return List.of();
		}
		List<List<Entry>> ranked = Stream.<List<Entry>>generate(ArrayList::new).limit(RANKS).toList();
		for (Entry e : entries) {
			int rank = Math.min(e.plain.rank(query.plain), e.spelled.rank(query.spelled));
			if (rank < RANKS && ranked.get(rank).size() < max) {
				ranked.get(rank).add(e);
			}
		}
		return ranked.stream().flatMap(List::stream).limit(max).map(Entry::place).toList();
	}

	/** Lower case, words only, other accents gone; an umlaut as its vowel, with an e behind it if {@code spelled}. */
	private static String key(String text, boolean spelled) {
		String e = spelled ? "e" : "";
		String lower = text.toLowerCase(Locale.GERMAN).replace("ä", "a" + e).replace("ö", "o" + e).replace("ü", "u" + e).replace("ß", "ss");
		return OTHER.matcher(Normalizer.normalize(lower, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")).replaceAll(" ").strip();
	}

	private record Query(String plain, String spelled) {

		static Query of(String text) {
			String composed = Normalizer.normalize(text, Normalizer.Form.NFC);
			return new Query(key(composed, false), key(composed, true));
		}

		String first() {
			return plain.split(" ", 2)[0];
		}
	}

	/** Name and region in one way to write them, each with a blank in front. */
	private record Words(String name, String region) {

		/** 0: this very name, maybe with its region behind it; 1: begins like it; 2: a later word does; RANKS: none of it. */
		int rank(String query) {
			String[] words = query.split(" ");
			String all = name + region;
			if (!name.contains(" " + words[0]) || !Arrays.stream(words).allMatch(w -> all.contains(" " + w))) {
				return RANKS;
			}
			return (" " + query + " ").startsWith(name + " ") ? 0 : name.startsWith(" " + words[0]) ? 1 : 2;
		}
	}

	private record Entry(String name, String region, double latitude, double longitude, Words plain, Words spelled) {

		static Entry of(String line) {
			String[] f = line.split("\t", -1);
			return new Entry(f[0], f[1], Double.parseDouble(f[2]), Double.parseDouble(f[3]), words(f, false), words(f, true));
		}

		private static Words words(String[] f, boolean spelled) {
			return new Words(" " + key(f[0], spelled), " " + key(f[1], spelled));
		}

		Place place() {
			WeatherFactory factory = WeatherFactory.eINSTANCE;
			Place place = factory.createPlace();
			place.setName(name);
			place.setRegion(region);
			GeoPosition position = factory.createGeoPosition();
			position.setLatitude(latitude);
			position.setLongitude(longitude);
			place.setPosition(position);
			return place;
		}
	}

}
