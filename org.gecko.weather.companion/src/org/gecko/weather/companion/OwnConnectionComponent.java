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

import java.time.Duration;
import java.util.Date;
import java.util.function.Supplier;

import org.eclipse.fennec.services.common.CallPrincipal;
import org.gecko.weather.outlook.model.outlook.Access;
import org.gecko.weather.outlook.model.outlook.OutlookFactory;
import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * {@link OwnConnection} for the person a verified token names. Without a login it is not offered,
 * whatever the configuration says about the outlook.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
@Component(property = {
		"service.exported.interfaces=org.gecko.weather.companion.OwnConnection",
		"service.exported.configs=fennec.rest",
		"service.exported.intents=fennec.bearer",
		"ddsr.provider.name=gecko-weather" })
public class OwnConnectionComponent implements OwnConnection {

	/** So long a person waits for an answer that holds now instead of the last one. */
	private static final Duration PATIENCE = Duration.ofSeconds(3);

	private final Supplier<String> caller;
	private final Connections connections;

	/** @param model holds the export until the outlook model is registered with Fennec EMF */
	@Activate
	public OwnConnectionComponent(@Reference Connections connections, @Reference OutlookFactory model) {
		this(connections, CallPrincipal::subject);
	}

	OwnConnectionComponent(Connections connections, Supplier<String> caller) {
		this.connections = connections;
		this.caller = caller;
	}

	@Override
	public Access access() {
		String owner = caller.get();
		Access shown = OutlookFactory.eINSTANCE.createAccess();
		connections.clientId(owner).ifPresent(id -> {
			shown.setClientId(id);
			String name = Connections.nameOf(owner);
			shown.setConnection(connections.check(name, PATIENCE).name());
			connections.lastContact(name).map(Date::from).ifPresent(shown::setLastContact);
			connections.keptUntil(name).map(Date::from).ifPresent(shown::setKeptUntil);
		});
		return shown;
	}

	@Override
	public Access connect(Access access) {
		connections.connect(caller.get(), access == null ? null : access.getClientId(), access == null ? null : access.getSecret());
		return access();
	}

	@Override
	public void disconnect() {
		connections.disconnect(caller.get());
	}

}
