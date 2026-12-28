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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.eclipse.emf.ecore.EAttribute;
import org.eclipse.emf.ecore.EStructuralFeature;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.gecko.weather.model.weather.MeasuredValue;
import org.gecko.weather.model.weather.Provenance;
import org.gecko.weather.model.weather.Quality;
import org.gecko.weather.model.weather.SourceDataset;
import org.gecko.weather.model.weather.Uncertainty;
import org.gecko.weather.model.weather.WeatherFactory;
import org.gecko.weather.model.weather.WeatherPackage;

/**
 * The form a dataset travels in: what its values share with its header is said once, in the header.
 * A value that leaves something out means the header's; of a forecast also the distance and the lead
 * time, which follow from the header.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
public final class ShortForm {

	/** Header attribute → the attribute of a value's provenance that repeats it. */
	private static final Map<EAttribute, EAttribute> SHARED = shared(
			List.of("providerId", "productId", "modelRun", "issuedAt", "retrievedAt", "origin", "stationId",
					"distanceMeters", "licence", "attribution"));

	private ShortForm() {
	}

	/** A copy of the dataset's header, without values. */
	public static SourceDataset header(SourceDataset dataset) {
		SourceDataset header = WeatherFactory.eINSTANCE.createSourceDataset();
		for (EStructuralFeature f : dataset.eClass().getEAllStructuralFeatures()) {
			if (f == WeatherPackage.Literals.SOURCE_DATASET__VALUES || !dataset.eIsSet(f)) {
				continue;
			}
			header.eSet(f, f instanceof EAttribute ? dataset.eGet(f) : EcoreUtil.copy(dataset.getCell()));
		}
		return header;
	}

	/** A shortened copy; the given dataset stays as it is. */
	public static SourceDataset shorten(SourceDataset dataset) {
		SourceDataset copy = EcoreUtil.copy(dataset);
		for (MeasuredValue value : copy.getValues()) {
			Provenance p = value.getProvenance();
			if (p != null) {
				SHARED.forEach((of, in) -> {
					if (Objects.equals(copy.eGet(of), p.eGet(in))) {
						p.eUnset(in);
					}
				});
			}
			Uncertainty u = value.getUncertainty();
			if (u != null && u.getQuality() == Quality.FORECAST) {
				if (u.getSpatialMeters() == copy.getDistanceMeters()) {
					u.eUnset(WeatherPackage.Literals.UNCERTAINTY__SPATIAL_METERS);
				}
				if (Objects.equals(u.getLeadTime(), leadTime(copy, value))) {
					u.eUnset(WeatherPackage.Literals.UNCERTAINTY__LEAD_TIME);
				}
			}
		}
		return copy;
	}

	/** Makes a shortened dataset whole again, in place, and returns it. */
	public static SourceDataset restore(SourceDataset dataset) {
		for (MeasuredValue value : dataset.getValues()) {
			Provenance p = value.getProvenance();
			if (p == null) {
				p = WeatherFactory.eINSTANCE.createProvenance();
				value.setProvenance(p);
			}
			for (Map.Entry<EAttribute, EAttribute> e : SHARED.entrySet()) {
				if (!p.eIsSet(e.getValue()) && dataset.eIsSet(e.getKey())) {
					p.eSet(e.getValue(), dataset.eGet(e.getKey()));
				}
			}
			Uncertainty u = value.getUncertainty();
			if (u != null && u.getQuality() == Quality.FORECAST) {
				if (!u.eIsSet(WeatherPackage.Literals.UNCERTAINTY__SPATIAL_METERS)) {
					u.setSpatialMeters(dataset.getDistanceMeters());
				}
				if (u.getLeadTime() == null) {
					u.setLeadTime(leadTime(dataset, value));
				}
			}
		}
		return dataset;
	}

	private static Duration leadTime(SourceDataset dataset, MeasuredValue value) {
		return dataset.getIssuedAt() == null || value.getValidAt() == null ? null
				: Duration.between(dataset.getIssuedAt(), value.getValidAt());
	}

	private static Map<EAttribute, EAttribute> shared(List<String> names) {
		return names.stream().collect(Collectors.toUnmodifiableMap(
				n -> (EAttribute) WeatherPackage.Literals.SOURCE_DATASET.getEStructuralFeature(n),
				n -> (EAttribute) WeatherPackage.Literals.PROVENANCE.getEStructuralFeature(n)));
	}

}
