package hu.blackbelt.judo.tatami.workflow.pipeline.generator;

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

/**
 * An error of the {@code generate} goal logic ({@link GeneratorRunner}): bad input (unknown generator name, missing or
 * ambiguous model file, removed {@code discriminator}) or a failed generator with {@code failOnError}. The message is
 * the one the mojo shows. See change: yaml-pipeline-generators.
 */
public class GeneratorRunException extends RuntimeException {

    public GeneratorRunException(String message) {
        super(message);
    }

    public GeneratorRunException(String message, Throwable cause) {
        super(message, cause);
    }
}
