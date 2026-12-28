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
package org.gecko.weather.sites;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.Origin;
import org.gecko.weather.model.weather.Provenance;
import org.gecko.weather.model.weather.Quality;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.Uncertainty;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.model.weather.WeatherPackage;
import org.junit.jupiter.api.Test;

class ShortFormTest {

	private static final WeatherFactory F = WeatherFactory.eINSTANCE;
	private static final Instant ISSUED = Instant.parse("2026-12-28T09:00:00Z");

	@Test
	void whatIsShortenedIsRestoredExactly() {
		SourceDataset original = dataset();
		SourceDataset before = EcoreUtil.copy(original);

		SourceDataset restored = ShortForm.restore(ShortForm.shorten(original));

		assertThat(EcoreUtil.equals(restored, before)).isTrue();
		assertThat(EcoreUtil.equals(original, before)).as("the original is not touched").isTrue();
	}

	@Test
	void aValueKeepsOnlyWhatIsItsOwn() {
		Provenance p = ShortForm.shorten(dataset()).getValues().get(0).getProvenance();

		assertThat(p.getSourceElement()).isEqualTo("TTT");
		assertThat(p.getProviderId()).isNull();
		assertThat(p.getAttribution()).isNull();
	}

	@Test
	void whatDiffersFromTheHeaderStays() {
		SourceDataset original = dataset();
		original.getValues().get(0).getProvenance().setStationId("elsewhere");
		original.getValues().get(0).getUncertainty().setLeadTime(Duration.ofHours(7));

		MeasuredValue restored = ShortForm.restore(ShortForm.shorten(original)).getValues().get(0);

		assertThat(restored.getProvenance().getStationId()).isEqualTo("elsewhere");
		assertThat(restored.getUncertainty().getLeadTime()).isEqualTo(Duration.ofHours(7));
	}

	@Test
	void aHeaderSaysEverythingButTheValues() {
		SourceDataset header = ShortForm.header(dataset());

		assertThat(header.getValues()).isEmpty();
		assertThat(header.getStationId()).isEqualTo("10487");
		assertThat(header.getIssuedAt()).isEqualTo(ISSUED);
		assertThat(header.eIsSet(WeatherPackage.Literals.SOURCE_DATASET__EXPECTED_REFRESH)).isFalse();
	}

	private static SourceDataset dataset() {
		SourceDataset d = F.createSourceDataset();
		d.setProviderId("dwd");
		d.setProductId("MOSMIX_L");
		d.setIssuedAt(ISSUED);
		d.setModelRun(ISSUED.minusSeconds(3600));
		d.setRetrievedAt(ISSUED.plusSeconds(60));
		d.setOrigin(Origin.STATION);
		d.setStationId("10487");
		d.setDistanceMeters(466.01);
		d.setLicence("GeoNutzV");
		d.setAttribution("Deutscher Wetterdienst");
		for (int hour = 1; hour <= 3; hour++) {
			MeasuredValue v = F.createMeasuredValue();
			v.setValidAt(ISSUED.plusSeconds(hour * 3600L));
			v.setValue(hour);
			Provenance p = F.createProvenance();
			p.setProviderId("dwd");
			p.setProductId("MOSMIX_L");
			p.setSourceElement("TTT");
			p.setIssuedAt(ISSUED);
			p.setModelRun(ISSUED.minusSeconds(3600));
			p.setRetrievedAt(ISSUED.plusSeconds(60));
			p.setOrigin(Origin.STATION);
			p.setStationId("10487");
			p.setDistanceMeters(466.01);
			p.setLicence("GeoNutzV");
			p.setAttribution("Deutscher Wetterdienst");
			v.setProvenance(p);
			Uncertainty u = F.createUncertainty();
			u.setQuality(Quality.FORECAST);
			u.setSpatialMeters(466.01);
			u.setLeadTime(Duration.ofHours(hour));
			v.setUncertainty(u);
			d.getValues().add(v);
		}
		return d;
	}

}
