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

import org.eclipse.fennec.services.common.CallPrincipal;
import org.osgi.service.component.annotations.Component;

/**
 * The owner from the verified token of a remote call: the claim the provider role names as
 * {@code subject.claim}. A call that crossed no verifier has none and is refused.
 *
 * @author Mark Hoffmann
 * @since 28.12.2026
 */
@Component
public class TokenCaller implements Caller {

	@Override
	public String owner() {
		String subject = CallPrincipal.subject();
		if (subject == null || subject.isBlank()) {
			throw new SecurityException("The call carries no verified owner");
		}
		return subject;
	}

}
