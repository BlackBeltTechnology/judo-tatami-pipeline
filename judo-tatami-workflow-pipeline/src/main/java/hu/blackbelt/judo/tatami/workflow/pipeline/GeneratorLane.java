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

import hu.blackbelt.judo.tatami.core.workflow.work.DefaultWorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.Work;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkReport;
import hu.blackbelt.judo.tatami.core.workflow.work.WorkStatus;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Runs the generators of the parallel layout off the phase barriers.
 * <p>
 * A generator still starts when its phase starts ({@link #launcher(Work)} is a member of that phase and returns at
 * once), so it never sees a model before the model is produced and validated. It does not hold its phase open: the
 * following transformation phases run while it generates, and {@link #joinWork()} (the last step of the pipeline)
 * waits for every launched generator. The works after phase 4 do not read the PSM or UI model, so a generator only
 * shares its model with the works it already ran beside.
 * <p>
 * {@link #close()} waits for running generators too, so no generator writes files after the pipeline returned, even
 * when a transformation failed.
 */
@Slf4j
final class GeneratorLane implements AutoCloseable {

    private final ExecutorService executor;
    private final List<Future<WorkReport>> launched = new ArrayList<>();

    GeneratorLane(int generators) {
        AtomicInteger counter = new AtomicInteger();
        this.executor = Executors.newFixedThreadPool(Math.max(1, generators), runnable -> {
            Thread thread = new Thread(runnable, "pipeline-generator-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
    }

    /**
     * @param generator the (timed) generator work
     * @return a work that submits the generator to the lane and completes immediately
     */
    Work launcher(Work generator) {
        return new Work() {
            @Override
            public String getName() {
                return generator.getName();
            }

            @Override
            public WorkReport call() {
                synchronized (launched) {
                    launched.add(executor.submit(generator));
                }
                return new DefaultWorkReport(WorkStatus.COMPLETED);
            }
        };
    }

    /** @return a work that waits for every launched generator; FAILED with the error of the first failed one */
    Work joinWork() {
        return new Work() {
            @Override
            public String getName() {
                return "Generators (join)";
            }

            @Override
            public WorkReport call() {
                Throwable error = await();
                return error == null
                        ? new DefaultWorkReport(WorkStatus.COMPLETED)
                        : new DefaultWorkReport(WorkStatus.FAILED, error);
            }
        };
    }

    /** Waits for all launched generators; returns the first error or failed report, null when all completed. */
    private Throwable await() {
        List<Future<WorkReport>> futures;
        synchronized (launched) {
            futures = new ArrayList<>(launched);
        }
        Throwable first = null;
        for (Future<WorkReport> future : futures) {
            try {
                WorkReport report = future.get();
                if (first == null && report != null && report.getStatus() == WorkStatus.FAILED) {
                    first = report.getError() != null ? report.getError()
                            : new IllegalStateException("generator failed");
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return e;
            } catch (ExecutionException e) {
                if (first == null) {
                    first = e.getCause();
                }
            }
        }
        return first;
    }

    @Override
    public void close() {
        Throwable error = await();
        if (error != null) {
            log.debug("generator lane closed after a failed generator", error);
        }
        executor.shutdown();
    }
}
