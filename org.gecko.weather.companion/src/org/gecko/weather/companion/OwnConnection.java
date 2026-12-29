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

import org.gecko.weather.outlook.model.outlook.Access;
import org.gecko.weather.sites.SiteRefusedException;
import org.osgi.annotation.versioning.ProviderType;

/**
 * The person's own connection from a companion to the weather server, beside the one everybody shares.
 * They give the access they have created there; which server it is for is not theirs to say. Whose
 * connection it is comes from the login, never from an argument.
 * <p>
 * What is refused is a {@link SiteRefusedException} with one of the reasons below.
 *
 * @author Mark Hoffmann
 * @since 29.12.2026
 */
@ProviderType
public interface OwnConnection {

	/** Client id or secret is missing, or has characters no access has. */
	String ACCESS = "ACCESS";
	/** The access is used on this companion already; each connection needs one of its own. */
	String IN_USE = "IN_USE";
	/** The companion has as many connections as it keeps. */
	String FULL = "FULL";
	/** The companion is just starting. */
	String NOT_READY = "NOT_READY";

	/** The access as far as it is shown: never with its secret, and empty when there is none. */
	Access access();

	/**
	 * Keeps the access and connects with it; whether the server takes it shows in {@link #access()} a
	 * little later. Another client id replaces the connection, and what the former one fetched goes.
	 */
	Access connect(Access access) throws SiteRefusedException;

	/** Forgets the access and everything fetched with it. Without one there is nothing to do. */
	void disconnect();

}
