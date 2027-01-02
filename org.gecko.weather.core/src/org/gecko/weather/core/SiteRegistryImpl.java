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
package org.gecko.weather.core;

import static java.util.Objects.requireNonNull;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.Supplier;

import org.gecko.weather.api.SiteRegistration;
import org.gecko.weather.api.SiteRegistry;
import org.gecko.weather.api.SiteStations;
import org.gecko.weather.api.UnknownSiteException;
import org.gecko.weather.api.repository.WeatherRepository;
import org.gecko.weather.api.spi.SiteBindingResolver;
import org.gecko.weather.model.weather.BindingOrigin;
import org.gecko.weather.model.weather.GeoPosition;
import org.gecko.weather.model.weather.Site;
import org.gecko.weather.model.weather.SourceBinding;
import org.gecko.weather.model.weather.StationBinding;
import org.gecko.weather.model.weather.WeatherFactory;

/**
 * {@link SiteRegistry} over the repository and whatever {@link SiteBindingResolver}s are present at
 * the time of a call. Plain Java; the resolvers come through a supplier so that the OSGi layer can
 * hand in the live whiteboard list.
 * <p>
 * Binding rules: per product, up to {@code maxStationBindings} stations ranked by distance (grid
 * products yield one cell); a manual assignment is rank 0 and pushes the automatic ones down; stations
 * added by hand follow the first one, whichever that is, so the rank tells them from an assignment;
 * {@link #rebind} replaces the automatic bindings of the products whose resolver is present and keeps
 * the others: a provider that is not there (yet) takes nothing away.
 * <p>
 * Changes are serialised: each loads a site and saves it whole, so two at once would lose one, or bring
 * back a site that was just removed.
 *
 * @author Mark Hoffmann
 * @since 03.10.2026
 */
public class SiteRegistryImpl implements SiteRegistry {

	private final WeatherRepository repository;
	private final Supplier<? extends Collection<SiteBindingResolver>> resolvers;
	private final CoreSettings settings;
	private final Clock clock;

	public SiteRegistryImpl(WeatherRepository repository, Supplier<? extends Collection<SiteBindingResolver>> resolvers,
			CoreSettings settings, Clock clock) {
		this.repository = requireNonNull(repository, "repository");
		this.resolvers = requireNonNull(resolvers, "resolvers");
		this.settings = requireNonNull(settings, "settings");
		this.clock = requireNonNull(clock, "clock");
	}

	@Override
	public synchronized Site register(SiteRegistration registration) {
		requireNonNull(registration, "registration");
		String id = registration.id().orElseGet(() -> UUID.randomUUID().toString());
		if (repository.loadSite(id).isPresent()) {
			throw new IllegalArgumentException("Site already registered: " + id);
		}
		Site site = unbound(id, registration);
		site.setRegisteredAt(clock.instant());
		site.setActive(true);
		registration.attributes().forEach((k, v) -> site.getAttributes().put(k, v));
		site.getBindings().addAll(resolveAutomatic(site, settings.maxStationBindings()));
		renumber(site);
		repository.saveSite(site);
		return site;
	}

	@Override
	public List<SourceBinding> propose(SiteRegistration registration, int max) {
		Site site = unbound("", requireNonNull(registration, "registration"));
		site.getBindings().addAll(resolveAutomatic(site, max));
		renumber(site);
		return List.copyOf(site.getBindings());
	}

	private Site unbound(String id, SiteRegistration registration) {
		WeatherFactory f = WeatherFactory.eINSTANCE;
		Site site = f.createSite();
		site.setId(id);
		site.setName(registration.name());
		GeoPosition position = f.createGeoPosition();
		position.setLatitude(registration.latitude());
		position.setLongitude(registration.longitude());
		registration.elevation().ifPresent(position::setElevation);
		site.setPosition(position);
		site.setTimeZone(registration.timeZone().orElse(settings.defaultTimeZone()).getId());
		return site;
	}

	@Override
	public Optional<Site> get(String siteId) {
		return repository.loadSite(requireNonNull(siteId, "siteId"));
	}

	@Override
	public List<Site> list() {
		return repository.loadSites();
	}

	@Override
	public synchronized Site rebind(String siteId) {
		Site site = require(siteId);
		Collection<SiteBindingResolver> present = resolvers.get();
		List<SourceBinding> kept = site.getBindings().stream()
				.filter(b -> b.getOrigin() == BindingOrigin.MANUAL || present.stream().noneMatch(r -> resolves(r, b))).toList();
		List<SourceBinding> automatic = resolveAutomatic(present, site, settings.maxStationBindings());
		site.getBindings().clear();
		site.getBindings().addAll(kept);
		site.getBindings().addAll(automatic);
		renumber(site);
		repository.saveSite(site);
		return site;
	}

	@Override
	public synchronized SourceBinding assign(String siteId, String providerId, String productId, String locationId) {
		requireNonNull(providerId, "providerId");
		requireNonNull(productId, "productId");
		requireNonNull(locationId, "locationId");
		Site site = require(siteId);
		SourceBinding binding = bind(site, providerId, productId, locationId);
		// a previous manual binding of the same product is replaced, not stacked
		site.getBindings().removeIf(b -> sameProduct(b, binding) && isAssigned(b));
		site.getBindings().add(0, binding);
		renumber(site);
		repository.saveSite(site);
		return binding;
	}

	@Override
	public synchronized Site unassign(String siteId, String providerId, String productId) {
		Site site = require(siteId);
		boolean had = site.getBindings().removeIf(b -> isAssigned(b)
				&& b.getProviderId().equals(providerId) && b.getProductId().equals(productId));
		if (had) {
			renumber(site);
			repository.saveSite(site);
		}
		return site;
	}

	@Override
	public synchronized Site add(String siteId, String providerId, String productId, String locationId) {
		Site site = require(siteId);
		SourceBinding binding = bind(site, requireNonNull(providerId, "providerId"), requireNonNull(productId, "productId"),
				requireNonNull(locationId, "locationId"));
		if (stationOf(binding).isEmpty()) {
			throw new IllegalArgumentException("Only stations are added: " + providerId + "/" + productId);
		}
		if (site.getBindings().stream().noneMatch(b -> SiteStations.isAdded(b) && sameStation(b, binding))) {
			// any rank but 0 until they are numbered
			binding.setRank(1);
			site.getBindings().add(binding);
			renumber(site);
			repository.saveSite(site);
		}
		return site;
	}

	@Override
	public synchronized Site drop(String siteId, String providerId, String productId, String locationId) {
		Site site = require(siteId);
		if (site.getBindings().removeIf(b -> SiteStations.isAdded(b) && b.getProviderId().equals(providerId)
				&& b.getProductId().equals(productId) && stationOf(b).filter(id -> id.equals(locationId)).isPresent())) {
			renumber(site);
			repository.saveSite(site);
		}
		return site;
	}

	@Override
	public synchronized Site rename(String siteId, String name) {
		Site site = require(siteId);
		site.setName(requireNonNull(name, "name"));
		repository.saveSite(site);
		return site;
	}

	@Override
	public synchronized void deactivate(String siteId) {
		Site site = require(siteId);
		site.setActive(false);
		repository.saveSite(site);
	}

	@Override
	public synchronized void remove(String siteId) {
		require(siteId);
		repository.deleteSite(siteId);
	}

	// --- internals -------------------------------------------------------------------------

	private Site require(String siteId) {
		return repository.loadSite(requireNonNull(siteId, "siteId")).orElseThrow(() -> new UnknownSiteException(siteId));
	}

	/** A binding made by hand, not in the site yet. */
	private SourceBinding bind(Site site, String providerId, String productId, String locationId) {
		SiteBindingResolver resolver = resolvers.get().stream()
				.filter(r -> providerId.equals(r.providerId()) && productId.equals(r.productId())).findFirst()
				.orElseThrow(() -> new IllegalArgumentException(
						"No binding resolver for " + providerId + "/" + productId + " is present"));
		SourceBinding binding = resolver.bind(site, locationId).orElseThrow(() -> new IllegalArgumentException(
				"Location " + locationId + " is unknown to " + providerId + "/" + productId));
		binding.setOrigin(BindingOrigin.MANUAL);
		binding.setResolvedAt(clock.instant());
		return binding;
	}

	private List<SourceBinding> resolveAutomatic(Site site, int max) {
		return resolveAutomatic(resolvers.get(), site, max);
	}

	private List<SourceBinding> resolveAutomatic(Collection<SiteBindingResolver> present, Site site, int max) {
		List<SourceBinding> result = new ArrayList<>();
		for (SiteBindingResolver resolver : present) {
			List<SourceBinding> bindings = resolver.resolve(site, max);
			for (SourceBinding b : bindings) {
				b.setOrigin(BindingOrigin.AUTOMATIC);
				if (b.getResolvedAt() == null) {
					b.setResolvedAt(clock.instant());
				}
				result.add(b);
			}
		}
		return result;
	}

	/**
	 * Ranks per product: first the one assigned by hand or else the nearest automatic one, then those added
	 * by hand, then the rest, each by distance. Only station bindings are ranked against each other; a grid
	 * product has one cell and gets rank 0.
	 */
	private static void renumber(Site site) {
		Map<String, List<SourceBinding>> products = new TreeMap<>();
		site.getBindings().forEach(b -> products.computeIfAbsent(b.getProviderId() + "/" + b.getProductId(), k -> new ArrayList<>()).add(b));
		List<SourceBinding> ordered = new ArrayList<>();
		for (List<SourceBinding> product : products.values()) {
			product.sort(Comparator.comparingInt((SourceBinding b) -> isAssigned(b) ? 0 : b.getOrigin() == BindingOrigin.MANUAL ? 2 : 1)
					.thenComparingDouble(SourceBinding::getDistanceMeters));
			SourceBinding first = product.removeFirst();
			product.sort(Comparator.comparingInt((SourceBinding b) -> b.getOrigin() == BindingOrigin.MANUAL ? 0 : 1)
					.thenComparingDouble(SourceBinding::getDistanceMeters));
			product.addFirst(first);
			for (int rank = 0; rank < product.size(); rank++) {
				product.get(rank).setRank(rank);
			}
			ordered.addAll(product);
		}
		// keep the model's list in the same order, so the file reads naturally
		site.getBindings().clear();
		site.getBindings().addAll(ordered);
	}

	private static boolean isAssigned(SourceBinding binding) {
		return binding.getOrigin() == BindingOrigin.MANUAL && binding.getRank() == 0;
	}

	private static boolean sameStation(SourceBinding a, SourceBinding b) {
		return sameProduct(a, b) && stationOf(a).equals(stationOf(b));
	}

	private static Optional<String> stationOf(SourceBinding binding) {
		return binding instanceof StationBinding s && s.getStation() != null ? Optional.ofNullable(s.getStation().getId()) : Optional.empty();
	}

	private static boolean resolves(SiteBindingResolver resolver, SourceBinding binding) {
		return resolver.providerId().equals(binding.getProviderId()) && resolver.productId().equals(binding.getProductId());
	}

	private static boolean sameProduct(SourceBinding a, SourceBinding b) {
		return a.getProviderId().equals(b.getProviderId()) && a.getProductId().equals(b.getProductId());
	}

	/** Visible for the OSGi layer: which station ids a site is bound to for a product. */
	static List<String> stationIds(Site site, String providerId, String productId) {
		return site.getBindings().stream().filter(b -> b instanceof StationBinding)
				.filter(b -> providerId.equals(b.getProviderId()) && productId.equals(b.getProductId()))
				.map(b -> ((StationBinding) b).getStation().getId()).toList();
	}

}
