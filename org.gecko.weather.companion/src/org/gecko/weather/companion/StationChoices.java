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

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.Properties;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;

/**
 * Who has chosen which site for the station's measurements, in one file beside the accesses. A person is
 * in it by the name of their connection, a hash. A choice stays while its site is away, and counts again
 * when the site is back.
 *
 * @author Mark Hoffmann
 * @since 30.12.2026
 */
@Component(configurationPid = Connections.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = StationChoices.class)
public class StationChoices {

	/** Not one of the {@code .properties} beside it, which are accesses. */
	static final String FILE = "station-sites";

	private final Path file;
	private final Properties choices = new Properties();

	@Activate
	public StationChoices(Connections.Config config) {
		file = Path.of(config.folder()).resolve(FILE);
		if (Files.exists(file)) {
			try (Reader in = Files.newBufferedReader(file)) {
				choices.load(in);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}
	}

	/** @param owner who asks; nobody has no choice */
	synchronized Optional<String> get(String owner) {
		return owner == null || owner.isBlank() ? Optional.empty() : Optional.ofNullable(choices.getProperty(Connections.nameOf(owner)));
	}

	/** @param siteId null or empty for no choice */
	synchronized void put(String owner, String siteId) {
		String name = Connections.nameOf(owner);
		boolean none = siteId == null || siteId.isBlank();
		Object before = none ? choices.remove(name) : choices.setProperty(name, siteId);
		if (none ? before == null : siteId.equals(before)) {
			return;
		}
		try {
			save();
		} catch (IOException e) {
			if (before == null) {
				choices.remove(name);
			} else {
				choices.put(name, before);
			}
			throw new UncheckedIOException(e);
		}
	}

	private void save() throws IOException {
		Files.createDirectories(file.getParent());
		Path part = Files.createTempFile(file.getParent(), FILE, ".part");
		try {
			try (Writer out = Files.newBufferedWriter(part)) {
				choices.store(out, null);
			}
			Files.move(part, file, ATOMIC_MOVE, REPLACE_EXISTING);
		} finally {
			Files.deleteIfExists(part);
		}
	}

}
