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
package org.gecko.weather.tenant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.gecko.weather.api.SiteRegistration;
import org.gecko.weather.core.CoreSettings;
import org.gecko.weather.core.SiteRegistryImpl;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.model.weather.WeatherReport;
import org.gecko.weather.repository.file.XmiFolderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class OwnerDataComponentTest {

	@TempDir
	Path tmp;

	private XmiFolderRepository repository;
	private SiteRegistryImpl registry;
	private OwnerDataComponent service;

	@BeforeEach
	void setUp() {
		use(new XmiFolderRepository(tmp));
		register("home", "anna");
		register("garden", "anna");
		register("office", "bert");
		registry.register(SiteRegistration.of("nobody's", 51, 13).withId("nobody"));
	}

	@Test
	void everythingOfTheOwnerGoesAndNothingElse() throws IOException {
		service.forget("anna");

		assertThat(registry.list()).extracting(Site::getId).containsExactlyInAnyOrder("office", "nobody");
		assertThat(repository.loadReport("office")).isPresent();
		try (Stream<Path> left = Files.walk(tmp)) {
			assertThat(left.map(p -> p.getFileName().toString())).noneMatch(n -> n.startsWith("home") || n.startsWith("garden"));
		}
	}

	@Test
	void anUnknownOwnerAndARepetitionAreNoError() {
		service.forget("anna");
		assertThatCode(() -> service.forget("anna")).doesNotThrowAnyException();
		assertThatCode(() -> service.forget("carl")).doesNotThrowAnyException();
		assertThat(registry.list()).hasSize(2);
	}

	@Test
	void withoutAnOwnerNothingIsRemoved() {
		assertThatIllegalArgumentException().isThrownBy(() -> service.forget(null));
		assertThatIllegalArgumentException().isThrownBy(() -> service.forget(" "));
		assertThat(registry.list()).hasSize(4);
	}

	@Test
	void aFailedRemovalIsReportedAndCanBeRepeated() throws IOException {
		// something in the way of the report: a directory that is not empty cannot be deleted as a file
		Path report;
		try (Stream<Path> files = Files.walk(tmp.resolve("reports"))) {
			report = files.filter(p -> p.getFileName().toString().startsWith("home")).findFirst().orElseThrow();
		}
		Files.delete(report);
		Path obstacle = Files.createDirectory(report).resolve("x");
		Files.createFile(obstacle);

		assertThatThrownBy(() -> service.forget("anna")).isInstanceOf(RuntimeException.class);
		assertThat(registry.get("home")).as("still known, so that a repetition finds it").isPresent();

		Files.delete(obstacle);
		service.forget("anna");
		assertThat(registry.list()).extracting(Site::getId).containsExactlyInAnyOrder("office", "nobody");
	}

	private void use(XmiFolderRepository repository) {
		this.repository = repository;
		this.registry = new SiteRegistryImpl(repository, List::of, CoreSettings.DEFAULTS, Clock.systemUTC());
		this.service = new OwnerDataComponent(registry);
	}

	private void register(String id, String owner) {
		registry.register(SiteRegistration.of(id, 51, 13).withId(id).withAttributes(Map.of(Owners.ATTRIBUTE, owner)));
		WeatherReport report = WeatherFactory.eINSTANCE.createWeatherReport();
		report.setSiteId(id);
		repository.saveReport(report);
	}

}
