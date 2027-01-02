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

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.Instant;
import java.util.Collections;
import java.util.Dictionary;
import java.util.HexFormat;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

import org.gecko.weather.api.WeatherConnection;
import org.gecko.weather.api.WeatherConnection.State;
import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.companion.AccessStore.Stored;
import org.gecko.weather.sites.SiteRefusedException;
import org.osgi.framework.InvalidSyntaxException;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.ConfigurationPolicy;
import org.osgi.service.component.annotations.Deactivate;
import org.osgi.service.component.annotations.Reference;
import org.osgi.service.component.annotations.ReferenceCardinality;
import org.osgi.service.component.annotations.ReferencePolicy;
import org.osgi.service.metatype.annotations.AttributeDefinition;
import org.osgi.service.metatype.annotations.Designate;
import org.osgi.service.metatype.annotations.ObjectClassDefinition;

/**
 * The connections of single persons. Each is a node of the Remote Service Admin and a
 * {@code org.gecko.weather.portal.client}, both configured like the shared connection but for the
 * access; they are written when somebody gives one and deleted when it goes.
 * <p>
 * A connection is named after its owner by a hash, so that neither ids nor files show whose it is.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
@Designate(ocd = Connections.Config.class)
@Component(name = Connections.PID, configurationPolicy = ConfigurationPolicy.REQUIRE, service = Connections.class, immediate = true)
public class Connections {

	static final String PID = "org.gecko.weather.companion";
	static final String NODE = "org.eclipse.fennec.services.rsa.consumer";
	static final String CLIENT = "org.gecko.weather.portal.client";
	/** The connection everybody sees. */
	static final String SHARED = "default";
	static final String PERSONAL = "u-";

	private static final Logger LOG = Logger.getLogger(Connections.class.getName());
	private static final Pattern CLIENT_ID = Pattern.compile("[A-Za-z0-9._:@-]{1,255}");
	private static final Pattern SECRET = Pattern.compile("[!-~]{1,512}");

	@ObjectClassDefinition(name = "Gecko Weather companion", description = "Connections of single persons to the weather server")
	public @interface Config {
		@AttributeDefinition(description = "Folder for the accesses people give, readable for this process only.")
		String folder();

		@AttributeDefinition(description = "Client id of the shared connection, which nobody can use a second time.")
		String sharedClientId() default "";

		@AttributeDefinition(description = "How many persons can have a connection of their own.")
		int max() default 20;
	}

	private final ConfigurationAdmin configurations;
	private final WeatherRepository repository;
	private final AccessStore store;
	private final String sharedClientId;
	private final int max;
	private final List<WeatherConnection> live = new CopyOnWriteArrayList<>();
	/** Those that go because their access was replaced: how they fared says nothing about the new one. */
	private final Set<WeatherConnection> replaced = ConcurrentHashMap.newKeySet();
	private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "weather-own-connections");
		t.setDaemon(true);
		return t;
	});

	@Activate
	public Connections(@Reference ConfigurationAdmin configurations, @Reference WeatherRepository repository, Config config) {
		this.configurations = configurations;
		this.repository = repository;
		this.store = new AccessStore(Path.of(config.folder()));
		this.sharedClientId = config.sharedClientId();
		this.max = config.max();
	}

	@Deactivate
	void deactivate() {
		executor.shutdownNow();
	}

	/** With the shared connection there is something to configure the others after. */
	@Reference(cardinality = ReferenceCardinality.MULTIPLE, policy = ReferencePolicy.DYNAMIC)
	void addConnection(WeatherConnection connection) {
		live.add(connection);
		if (SHARED.equals(connection.name())) {
			executor.execute(this::restore);
		}
	}

	void removeConnection(WeatherConnection connection) {
		live.remove(connection);
		replaced.remove(connection);
	}

	static String nameOf(String owner) {
		if (owner == null || owner.isBlank()) {
			throw new SecurityException("The call carries no verified owner");
		}
		try {
			byte[] hash = MessageDigest.getInstance("SHA-256").digest(owner.getBytes(StandardCharsets.UTF_8));
			return PERSONAL + HexFormat.of().formatHex(hash, 0, 16);
		} catch (NoSuchAlgorithmException e) {
			throw new IllegalStateException(e);
		}
	}

	/** The client id of the owner's access. */
	Optional<String> clientId(String owner) {
		return store.get(nameOf(owner)).map(Stored::clientId);
	}

	/** Not there yet is on its way. */
	State state(String connection) {
		return live(connection).filter(c -> !replaced.contains(c)).map(WeatherConnection::state).orElse(State.PENDING);
	}

	/** As {@link #state}, but asked now if that was not just done. */
	State check(String connection, Duration patience) {
		live(connection).filter(c -> !replaced.contains(c)).ifPresent(c -> c.check(patience));
		return state(connection);
	}

	Optional<Instant> lastContact(String connection) {
		return live(connection).flatMap(WeatherConnection::lastContact);
	}

	Optional<Instant> keptUntil(String connection) {
		return live(connection).filter(c -> !replaced.contains(c)).flatMap(WeatherConnection::keptUntil);
	}

	synchronized void connect(String owner, String clientId, String secret) {
		String name = nameOf(owner);
		// "$[" would be read as a placeholder, for another secret of this companion say
		if (clientId == null || secret == null || !CLIENT_ID.matcher(clientId).matches() || !SECRET.matcher(secret).matches()
				|| secret.contains("$[")) {
			throw SiteRefusedException.of(OwnConnection.ACCESS, "client id and secret of an access are needed");
		}
		Map<String, Stored> all = store.all();
		Stored before = all.remove(name);
		if (clientId.equals(sharedClientId) || all.values().stream().anyMatch(s -> s.clientId().equals(clientId))) {
			throw SiteRefusedException.of(OwnConnection.IN_USE, "each connection needs an access of its own");
		}
		if (before == null && all.size() >= max) {
			throw SiteRefusedException.of(OwnConnection.FULL, "no more than " + max + " connections");
		}
		if (shared(NODE) == null || shared(CLIENT) == null) {
			throw SiteRefusedException.of(OwnConnection.NOT_READY, "the shared connection is not there yet");
		}
		if (before != null && !before.clientId().equals(clientId)) {
			drop(name);
		}
		Stored access = new Stored(clientId, secret);
		store.put(name, access);
		configure(name, access);
	}

	/** The access last: as long as it is there, a failed removal can be repeated. */
	synchronized void disconnect(String owner) {
		String name = nameOf(owner);
		drop(name);
		store.remove(name);
	}

	// --- internals -------------------------------------------------------------------------

	/** After a start: the connections that were there, and nothing of those that are not. */
	synchronized void restore() {
		try {
			Map<String, Stored> all = store.all();
			repository.loadSites().stream().filter(s -> s.getId().startsWith(PERSONAL))
					.filter(s -> !all.containsKey(s.getId().substring(0, Math.max(0, s.getId().indexOf('/')))))
					.forEach(s -> repository.deleteSite(s.getId()));
			all.forEach(this::configure);
			LOG.log(Level.INFO, "{0} connection(s) of single persons", all.size());
		} catch (RuntimeException e) {
			LOG.log(Level.WARNING, "The connections of single persons are not all there", e);
		}
	}

	private void drop(String name) {
		live(name).ifPresent(WeatherConnection::purge);
		try {
			configurations.getFactoryConfiguration(CLIENT, name, "?").delete();
			configurations.getFactoryConfiguration(NODE, name, "?").delete();
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		// also what a connection has left that is not running
		repository.loadSites().stream().filter(s -> s.getId().startsWith(name + "/")).forEach(s -> repository.deleteSite(s.getId()));
	}

	private void configure(String name, Stored access) {
		Dictionary<String, Object> node = shared(NODE);
		node.remove("consumer.id");
		node.put("registry.name", "gecko-weather-companion-" + name);
		node.put("client.id", access.clientId());
		node.put(".client.secret", access.secret());
		Dictionary<String, Object> client = shared(CLIENT);
		client.put("connection", name);
		client.put("client.target", "(fennec.node=" + name + ")");
		client.put("proxies.target", "(fennec.node=" + name + ")");
		client.put("client.id", access.clientId());
		client.put(".client.secret", access.secret());
		try {
			Optional<WeatherConnection> before = live(name);
			before.ifPresent(replaced::add);
			if (!configurations.getFactoryConfiguration(NODE, name, "?").updateIfDifferent(node)) {
				before.ifPresent(replaced::remove);
			}
			configurations.getFactoryConfiguration(CLIENT, name, "?").updateIfDifferent(client);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	/** What the shared connection is configured with, placeholders as they are written; null without it. */
	private Dictionary<String, Object> shared(String pid) {
		try {
			Configuration[] found = configurations.listConfigurations("(service.pid=" + pid + "~" + SHARED + ")");
			if (found == null) {
				return null;
			}
			Dictionary<String, Object> properties = found[0].getProperties();
			Dictionary<String, Object> copy = new Hashtable<>();
			for (String key : Collections.list(properties.keys())) {
				if (!key.startsWith("service.") && !key.startsWith(":")) {
					copy.put(key, properties.get(key));
				}
			}
			return copy;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		} catch (InvalidSyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

	private Optional<WeatherConnection> live(String name) {
		return live.stream().filter(c -> name.equals(c.name())).reduce((older, newer) -> newer);
	}

}
