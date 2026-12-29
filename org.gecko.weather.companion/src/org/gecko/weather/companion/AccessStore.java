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
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.TreeMap;

/**
 * The accesses people have given, one file each, readable for the companion's account only. The secret
 * lies in it as it is: the companion has to use it, and a key beside it would protect nothing.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
class AccessStore {

	private static final String SUFFIX = ".properties";

	/** An access with its secret, which {@link #toString()} leaves out. */
	record Stored(String clientId, String secret) {
		@Override
		public String toString() {
			return clientId;
		}
	}

	private final Path folder;

	AccessStore(Path folder) {
		this.folder = folder;
		try {
			Files.createDirectories(folder);
			Files.setPosixFilePermissions(folder, PosixFilePermissions.fromString("rwx------"));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	Optional<Stored> get(String connection) {
		Path file = file(connection);
		return Files.exists(file) ? Optional.of(read(file)) : Optional.empty();
	}

	Map<String, Stored> all() {
		Map<String, Stored> all = new TreeMap<>();
		try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*" + SUFFIX)) {
			for (Path file : files) {
				String name = file.getFileName().toString();
				all.put(name.substring(0, name.length() - SUFFIX.length()), read(file));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return all;
	}

	void put(String connection, Stored access) {
		Properties p = new Properties();
		p.setProperty("client.id", access.clientId());
		p.setProperty("client.secret", access.secret());
		try {
			Path part = Files.createTempFile(folder, connection, ".part",
					PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
			try {
				try (Writer out = Files.newBufferedWriter(part)) {
					p.store(out, null);
				}
				Files.move(part, file(connection), ATOMIC_MOVE, REPLACE_EXISTING);
			} finally {
				Files.deleteIfExists(part);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	void remove(String connection) {
		try {
			Files.deleteIfExists(file(connection));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private Path file(String connection) {
		return folder.resolve(connection + SUFFIX);
	}

	private static Stored read(Path file) {
		Properties p = new Properties();
		try (Reader in = Files.newBufferedReader(file)) {
			p.load(in);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return new Stored(p.getProperty("client.id", ""), p.getProperty("client.secret", ""));
	}

}
