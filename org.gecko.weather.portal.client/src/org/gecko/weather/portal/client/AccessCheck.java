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
package org.gecko.weather.portal.client;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

/**
 * Asks the identity provider for a token with an access, to learn whether it still gives one. The token
 * itself is thrown away: the calls get theirs from Fennec Services, which keeps it until it expires and
 * so does not notice when the access ends.
 *
 * @author Mark Hoffmann
 * @since 02.01.2027
 */
class AccessCheck implements AutoCloseable {

	enum Answer {
		ACCEPTED,
		/** The identity provider knows no such access, or another secret for it. */
		REFUSED,
		/** Not reached, or an answer that says nothing about the access. */
		UNKNOWN
	}

	private static final Duration TIMEOUT = Duration.ofSeconds(5);

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
	private final HttpRequest request;

	/** @param tokenUri empty where no access is needed; then it is always accepted */
	AccessCheck(String tokenUri, String clientId, String secret) {
		request = tokenUri == null || tokenUri.isBlank() ? null
				: HttpRequest.newBuilder(URI.create(tokenUri)).timeout(TIMEOUT).header("Authorization", basic(clientId, secret))
						.header("Content-Type", "application/x-www-form-urlencoded").header("Accept", "application/json")
						.POST(BodyPublishers.ofString("grant_type=client_credentials")).build();
	}

	Answer ask() {
		if (request == null) {
			return Answer.ACCEPTED;
		}
		try {
			HttpResponse<String> response = http.send(request, BodyHandlers.ofString());
			if (response.statusCode() == 200) {
				return Answer.ACCEPTED;
			}
			// RFC 6749 5.2; a gateway in front may answer 401 as well, but not with one of these
			boolean refused = (response.statusCode() == 400 || response.statusCode() == 401)
					&& (response.body().contains("\"invalid_client\"") || response.body().contains("\"unauthorized_client\""));
			return refused ? Answer.REFUSED : Answer.UNKNOWN;
		} catch (IOException e) {
			return Answer.UNKNOWN;
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			return Answer.UNKNOWN;
		}
	}

	@Override
	public void close() {
		http.shutdownNow();
	}

	private static String basic(String clientId, String secret) {
		return "Basic " + Base64.getEncoder().encodeToString((form(clientId) + ":" + form(secret)).getBytes(StandardCharsets.UTF_8));
	}

	private static String form(String value) {
		return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8);
	}

}
