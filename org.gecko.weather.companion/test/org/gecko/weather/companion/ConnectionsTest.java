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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.Dictionary;
import java.util.Hashtable;
import java.util.Map;
import java.util.TreeMap;

import org.gecko.weather.api.WeatherConnection;
import org.gecko.weather.api.WeatherConnection.State;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.outlook.model.outlook.Access;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.gecko.weather.repository.file.XmiFolderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.osgi.service.cm.Configuration;
import org.osgi.service.cm.ConfigurationAdmin;

/** Against the real files and repository; the configuration admin is a map. */
class ConnectionsTest {

	private static final String ANNA = Connections.nameOf("anna");
	private static final String BERT = Connections.nameOf("bert");

	@TempDir
	Path tmp;

	private final Map<String, Dictionary<String, Object>> configured = new TreeMap<>();
	private XmiFolderRepository repository;
	private Connections connections;
	private String caller = "anna";

	@BeforeEach
	void setUp() throws Exception {
		repository = new XmiFolderRepository(tmp.resolve("data"));
		Dictionary<String, Object> node = new Hashtable<>(Map.of("broker.url", "$[env:URL]", "client.id", "$[env:ID]", "service.pid", "x"));
		configured.put(Connections.NODE + "~default", node);
		configured.put(Connections.CLIENT + "~default", new Hashtable<>(Map.of("connection", "default", "intervalSeconds", "300")));
		connections = connections(2);
	}

	@Test
	void anAccessBecomesAConnectionLikeTheSharedOne() {
		Access shown = service().connect(access("access-anna", "s3cret"));

		assertThat(shown.getClientId()).isEqualTo("access-anna");
		assertThat(shown.getSecret()).as("never handed out").isNull();
		assertThat(shown.getConnection()).isEqualTo("PENDING");
		Dictionary<String, Object> node = configured.get(Connections.NODE + "~" + ANNA);
		assertThat(node.get("broker.url")).as("the administrator's server").isEqualTo("$[env:URL]");
		assertThat(node.get("client.id")).isEqualTo("access-anna");
		assertThat(node.get(".client.secret")).isEqualTo("s3cret");
		assertThat(node.get("service.pid")).isNull();
		Dictionary<String, Object> client = configured.get(Connections.CLIENT + "~" + ANNA);
		assertThat(client.get("connection")).isEqualTo(ANNA);
		assertThat(client.get("client.target")).isEqualTo("(fennec.node=" + ANNA + ")");
	}

	@Test
	void nobodySeesOrEndsTheConnectionOfSomebodyElse() {
		service().connect(access("access-anna", "a"));
		caller = "bert";
		assertThat(service().access().getClientId()).isNull();
		service().disconnect();
		service().connect(access("access-bert", "b"));
		service().disconnect();
		assertThat(configured).containsKey(Connections.NODE + "~" + ANNA).doesNotContainKey(Connections.NODE + "~" + BERT);
		caller = "anna";
		assertThat(service().access().getClientId()).isEqualTo("access-anna");
	}

	@Test
	void withoutAVerifiedCallerThereIsNothing() {
		for (String nobody : new String[] { null, " " }) {
			caller = nobody;
			assertThatThrownBy(() -> service().access()).isInstanceOf(SecurityException.class);
			assertThatThrownBy(() -> service().connect(access("a", "b"))).isInstanceOf(SecurityException.class);
			assertThatThrownBy(() -> service().disconnect()).isInstanceOf(SecurityException.class);
		}
	}

	@Test
	void whatIsNoAccessIsRefusedAndAPlaceholderAboveAll() {
		for (Access bad : new Access[] { null, access(null, "s"), access("a", null), access("", "s"), access("a", ""), access("a b", "s"),
				access("$[env:HOME]", "s"), access("a", "$[secret:weather_default_client_secret]"), access("a", "x$[env:HOME]"),
				access("a", "two\nlines"), access("a", "s".repeat(513)) }) {
			assertThatThrownBy(() -> service().connect(bad)).hasMessageStartingWith("ACCESS: ");
		}
		assertThat(configured).hasSize(2);
	}

	@Test
	void anAccessIsUsedOnceAndThereAreOnlySoMany() {
		assertThatThrownBy(() -> service().connect(access("shared", "s"))).hasMessageStartingWith("IN_USE: ");
		service().connect(access("access-anna", "a"));
		caller = "bert";
		assertThatThrownBy(() -> service().connect(access("access-anna", "a"))).hasMessageStartingWith("IN_USE: ");
		service().connect(access("access-bert", "b"));
		caller = "carl";
		assertThatThrownBy(() -> service().connect(access("access-carl", "c"))).hasMessageStartingWith("FULL: ");
		caller = "bert";
		service().connect(access("access-bert", "new"));
		assertThat(configured.get(Connections.NODE + "~" + BERT).get(".client.secret")).isEqualTo("new");
	}

	@Test
	void anotherAccessAndTheEndTakeWhatWasFetchedWithThem() {
		service().connect(access("access-anna", "a"));
		stored("default/home", ANNA + "/home", BERT + "/home");
		WeatherConnection live = live(ANNA, State.CONNECTED);
		connections.addConnection(live);
		assertThat(service().access().getConnection()).isEqualTo("CONNECTED");

		service().connect(access("access-anna", "newer"));
		assertThat(repository.loadSite(ANNA + "/home")).as("the same access with another secret").isPresent();
		service().connect(access("access-other", "a"));
		verify(live).purge();
		assertThat(repository.loadSites()).extracting(Site::getId).containsExactlyInAnyOrder("default/home", BERT + "/home");

		new OwnerDataComponent(connections, mock(StationChoices.class)).forget("anna");
		new OwnerDataComponent(connections, mock(StationChoices.class)).forget("anna");
		assertThat(service().access().getClientId()).isNull();
		assertThat(tmp.resolve("connections")).isEmptyDirectory();
		assertThat(configured).hasSize(2);
		assertThatThrownBy(() -> new OwnerDataComponent(connections, mock(StationChoices.class)).forget(" ")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void howTheFormerAccessFaredIsNotSaidOfTheNewOne() {
		service().connect(access("access-anna", "wrong"));
		WeatherConnection before = live(ANNA, State.FAILED);
		connections.addConnection(before);
		assertThat(service().connect(access("access-anna", "wrong")).getConnection()).as("nothing changed").isEqualTo("FAILED");
		assertThat(service().connect(access("access-anna", "right")).getConnection()).isEqualTo("PENDING");
		connections.removeConnection(before);
		connections.addConnection(live(ANNA, State.CONNECTED));
		assertThat(service().access().getConnection()).isEqualTo("CONNECTED");
	}

	@Test
	void lookingAtTheAccessChecksIt() {
		service().connect(access("access-anna", "a"));
		WeatherConnection live = live(ANNA, State.CONNECTED);
		Instant contact = Instant.parse("2027-01-02T13:09:16Z");
		when(live.lastContact()).thenReturn(Optional.of(contact));
		when(live.keptUntil()).thenReturn(Optional.of(contact.plusSeconds(60)));
		when(live.check(any())).then(c -> {
			when(live.state()).thenReturn(State.REFUSED);
			return State.REFUSED;
		});
		connections.addConnection(live);
		Access shown = service().access();
		assertThat(shown.getConnection()).isEqualTo("REFUSED");
		assertThat(shown.getLastContact()).isEqualTo(Date.from(contact));
		assertThat(shown.getKeptUntil()).isEqualTo(Date.from(contact.plusSeconds(60)));
		Dictionary<String, Object> client = configured.get(Connections.CLIENT + "~" + ANNA);
		assertThat(client.get("client.id")).isEqualTo("access-anna");
		assertThat(client.get(".client.secret")).isEqualTo("a");
	}

	@Test
	void aFailedRemovalCanBeRepeated() {
		service().connect(access("access-anna", "a"));
		WeatherConnection live = live(ANNA, State.CONNECTED);
		doAnswer(call -> {
			throw new IllegalStateException("disk");
		}).when(live).purge();
		connections.addConnection(live);
		assertThatThrownBy(() -> service().disconnect()).hasMessage("disk");
		assertThat(service().access().getClientId()).isEqualTo("access-anna");
	}

	@Test
	void aRestartBringsTheConnectionsBackAndClearsWhatHasNone() throws Exception {
		service().connect(access("access-anna", "a"));
		stored("default/home", ANNA + "/home", BERT + "/home");
		configured.remove(Connections.NODE + "~" + ANNA);
		configured.remove(Connections.CLIENT + "~" + ANNA);

		connections(2).restore();

		assertThat(configured.get(Connections.NODE + "~" + ANNA).get(".client.secret")).isEqualTo("a");
		assertThat(repository.loadSites()).extracting(Site::getId).containsExactlyInAnyOrder("default/home", ANNA + "/home");
	}

	@Test
	void theSecretIsReadableForThisAccountOnlyAndInNoText() throws IOException {
		service().connect(access("access-anna", "s3cret"));
		Path file = tmp.resolve("connections").resolve(ANNA + ".properties");
		assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(file))).isEqualTo("rw-------");
		assertThat(PosixFilePermissions.toString(Files.getPosixFilePermissions(file.getParent()))).isEqualTo("rwx------");
		assertThat(new AccessStore.Stored("id", "s3cret").toString()).doesNotContain("s3cret");
		assertThat(ANNA).doesNotContain("anna");
	}

	// --- helpers ---------------------------------------------------------------------------

	private OwnConnection service() {
		return new OwnConnectionComponent(connections, () -> caller);
	}

	private Connections connections(int max) throws Exception {
		ConfigurationAdmin admin = mock(ConfigurationAdmin.class);
		when(admin.getFactoryConfiguration(anyString(), anyString(), any())).thenAnswer(c -> configuration(c.getArgument(0) + "~" + c.getArgument(1)));
		when(admin.listConfigurations(anyString())).thenAnswer(c -> {
			String pid = c.<String>getArgument(0).replaceAll("^\\(service.pid=|\\)$", "");
			return configured.containsKey(pid) ? new Configuration[] { configuration(pid) } : null;
		});
		Connections.Config config = mock(Connections.Config.class);
		when(config.folder()).thenReturn(tmp.resolve("connections").toString());
		when(config.sharedClientId()).thenReturn("shared");
		when(config.max()).thenReturn(max);
		return new Connections(admin, repository, config);
	}

	private Configuration configuration(String pid) throws IOException {
		Configuration c = mock(Configuration.class);
		when(c.getProperties()).thenReturn(configured.get(pid));
		when(c.updateIfDifferent(any())).thenAnswer(u -> !u.getArgument(0).equals(configured.put(pid, u.getArgument(0))));
		doAnswer(d -> configured.remove(pid)).when(c).delete();
		return c;
	}

	private void stored(String... ids) {
		for (String id : ids) {
			Site site = WeatherFactory.eINSTANCE.createSite();
			site.setId(id);
			site.setName(id);
			repository.saveSite(site);
		}
	}

	private static WeatherConnection live(String name, State state) {
		WeatherConnection c = mock(WeatherConnection.class);
		when(c.name()).thenReturn(name);
		when(c.state()).thenReturn(state);
		return c;
	}

	private static Access access(String clientId, String secret) {
		Access a = OutlookFactory.eINSTANCE.createAccess();
		a.setClientId(clientId);
		a.setSecret(secret);
		return a;
	}

}
