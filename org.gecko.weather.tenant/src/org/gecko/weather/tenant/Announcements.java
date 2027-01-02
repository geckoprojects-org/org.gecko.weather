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

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Flow;
import java.util.concurrent.SubmissionPublisher;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import org.gecko.weather.api.spi.NewDataListener;
import org.gecko.weather.sites.SiteWeather;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Deactivate;

/**
 * Who is to be told that there is new data. A component of its own: the core announces to it, and what
 * serves the streams needs the core.
 *
 * @author Mark Hoffmann
 * @since 02.01.2027
 */
@Component(service = { NewDataListener.class, Announcements.class })
public class Announcements implements NewDataListener {

	/** The oldest one of an owner ends for one more: a stream costs the server a connection. */
	static final int MAX_STREAMS = 10;
	/** No longer: whether the caller still has the access is only asked when a stream begins. */
	static final Duration MAX_AGE = Duration.ofHours(6);
	/** More than an owner has sites; whoever falls behind further misses nothing but a repetition. */
	private static final int BUFFER = 64;

	private record Stream(SubmissionPublisher<String> values, Predicate<String> wanted) {
	}

	/** Guarded by this. */
	private final Map<String, Deque<Stream>> streams = new HashMap<>();

	/** Begins with an empty text as soon as nothing is missed any more; see {@link SiteWeather#changes}. */
	Flow.Publisher<String> of(String owner, Predicate<String> wanted) {
		return subscriber -> {
			Stream stream = new Stream(new SubmissionPublisher<>(Runnable::run, BUFFER), wanted);
			stream.values().subscribe(subscriber);
			Stream ended = null;
			synchronized (this) {
				Deque<Stream> own = streams.computeIfAbsent(owner, o -> new ArrayDeque<>());
				own.removeIf(s -> !s.values().hasSubscribers());
				own.add(stream);
				if (own.size() > MAX_STREAMS) {
					ended = own.poll();
				}
			}
			if (ended != null) {
				ended.values().close();
			}
			stream.values().offer("", null);
			CompletableFuture.delayedExecutor(MAX_AGE.toSeconds(), TimeUnit.SECONDS).execute(() -> stream.values().close());
		};
	}

	@Override
	public void newData(String siteId) {
		Map<String, Deque<Stream>> all;
		synchronized (this) {
			streams.values().forEach(own -> own.removeIf(s -> !s.values().hasSubscribers()));
			streams.values().removeIf(Deque::isEmpty);
			all = new HashMap<>();
			streams.forEach((owner, own) -> all.put(owner, new ArrayDeque<>(own)));
		}
		all.values().forEach(own -> own.stream().filter(s -> s.wanted().test(siteId)).forEach(s -> s.values().offer(siteId, null)));
	}

	/** The owner's sites themselves are others now. */
	void changed(String owner) {
		List<Stream> own;
		synchronized (this) {
			own = List.copyOf(streams.getOrDefault(owner, new ArrayDeque<>()));
		}
		own.forEach(s -> s.values().offer("", null));
	}

	@Deactivate
	synchronized void close() {
		streams.values().forEach(own -> own.forEach(s -> s.values().close()));
		streams.clear();
	}

}
