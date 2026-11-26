package hu.blackbelt.judo.tatami.workflow.pipeline;

/*-
 * #%L
 * Judo :: Tatami :: Workflow Pipeline
 * %%
 * Copyright (C) 2018 - 2023 BlackBelt Technology
 * %%
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * http://www.eclipse.org/legal/epl-2.0.
 *
 * This Source Code may also be made available under the following Secondary
 * Licenses when the conditions for such availability set forth in the Eclipse
 * Public License, v. 2.0 are satisfied: GNU General Public License, version 2
 * with the GNU Classpath Exception which is
 * available at https://www.gnu.org/software/classpath/license.html.
 *
 * SPDX-License-Identifier: EPL-2.0 OR GPL-2.0 WITH Classpath-exception-2.0
 * #L%
 */

import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Wall-clock timeline of one pipeline run: every phase and every work (transformation, validation, generator) is
 * wrapped by {@link #wrap(Work, String)} and records its start offset and duration relative to the run start.
 * {@link #summary()} renders the entries ordered by start, so the critical path (which work held a phase open)
 * can be read directly from the build log. Thread safe: works of a parallel phase record concurrently.
 */
final class PipelineTimeline {

    /** One recorded work or phase. */
    static final class Entry {
        final String name;
        final String phase;
        final long startNanos;
        final long durationNanos;
        final boolean failed;

        Entry(String name, String phase, long startNanos, long durationNanos, boolean failed) {
            this.name = name;
            this.phase = phase;
            this.startNanos = startNanos;
            this.durationNanos = durationNanos;
            this.failed = failed;
        }
    }

    private final long origin = System.nanoTime();
    private final ConcurrentLinkedQueue<Entry> entries = new ConcurrentLinkedQueue<>();

    /**
     * Wraps a work so that its wall-clock time is recorded under {@code phase}; the wrapper keeps the name and
     * returns the report of the wrapped work unchanged.
     *
     * @param work  the work to time
     * @param phase the phase label shown in the summary (the phase itself uses its own name)
     * @return the timed work
     */
    Work wrap(Work work, String phase) {
        return new Work() {
            @Override
            public String getName() {
                return work.getName();
            }

            @Override
            public WorkReport call() {
                long start = System.nanoTime();
                boolean failed = true;
                try {
                    WorkReport report = work.call();
                    failed = report == null || report.getStatus() == WorkStatus.FAILED;
                    return report;
                } finally {
                    entries.add(new Entry(work.getName(), phase, start - origin, System.nanoTime() - start, failed));
                }
            }
        };
    }

    /** @return the recorded entries ordered by start offset */
    List<Entry> entries() {
        List<Entry> sorted = new ArrayList<>(entries);
        sorted.sort(Comparator.comparingLong((Entry e) -> e.startNanos).thenComparing(e -> e.name));
        return sorted;
    }

    /** @return the timeline as a multi-line table: start, end, duration (seconds), phase, name */
    String summary() {
        List<Entry> sorted = entries();
        int phaseWidth = sorted.stream().mapToInt(e -> e.phase.length()).max().orElse(0);
        StringBuilder text = new StringBuilder("Pipeline timeline (start / end / duration in s):");
        for (Entry e : sorted) {
            text.append(String.format(Locale.ROOT, "%n  %7.2f %7.2f %7.2f  %-" + Math.max(phaseWidth, 1) + "s  %s%s",
                    seconds(e.startNanos), seconds(e.startNanos + e.durationNanos), seconds(e.durationNanos),
                    e.phase, e.name, e.failed ? "  FAILED" : ""));
        }
        text.append(String.format(Locale.ROOT, "%n  total %.2f s", seconds(System.nanoTime() - origin)));
        return text.toString();
    }

    private static double seconds(long nanos) {
        return nanos / 1_000_000_000.0;
    }
}
