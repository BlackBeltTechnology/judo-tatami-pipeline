package hu.blackbelt.judo.tatami.workflow;

/*-
 * #%L
 * Judo :: Tatami :: Workflow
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

import hu.blackbelt.judo.meta.esm.accesspoint.ActorType;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.AccessBuilder;
import hu.blackbelt.judo.meta.esm.accesspoint.util.builder.ActorTypeBuilder;
import hu.blackbelt.judo.meta.esm.namespace.Model;
import hu.blackbelt.judo.meta.esm.namespace.util.builder.ModelBuilder;
import hu.blackbelt.judo.meta.esm.runtime.EsmModel;
import hu.blackbelt.judo.meta.esm.structure.EntityType;
import hu.blackbelt.judo.meta.esm.structure.TransferObjectType;
import hu.blackbelt.judo.meta.esm.structure.TwoWayRelationMember;
import hu.blackbelt.judo.meta.esm.structure.util.builder.EntityTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.MappingBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TransferObjectTypeBuilder;
import hu.blackbelt.judo.meta.esm.structure.util.builder.TwoWayRelationMemberBuilder;
import org.eclipse.emf.common.util.URI;

import java.io.IOException;

import static hu.blackbelt.judo.meta.esm.accesspoint.ActorKind.SYSTEM;
import static hu.blackbelt.judo.meta.esm.runtime.EsmModel.buildEsmModel;
import static hu.blackbelt.judo.meta.esm.structure.MemberType.STORED;
import static hu.blackbelt.judo.meta.esm.structure.RelationKind.ASSOCIATION;
import static java.util.Arrays.asList;

public class EsmTestModel {

    public static final String MODEL_NAME = "test";

    public static final String FILE_LOCATION = "target/test-classes/esm/" + MODEL_NAME + "-esm.model";


    public static void createEsmModelAndSave() throws EsmModel.EsmValidationException, IOException {
        EsmModel esmModel = buildEsmModel().uri(URI.createURI(FILE_LOCATION)).build();

        final EntityType entityA = EntityTypeBuilder.create().withName("A").build();
        entityA.setMapping(MappingBuilder.create().withTarget(entityA).build());

        int requiredCardinality = 1;

        final EntityType entityB = EntityTypeBuilder.create().withName("B").build();
        entityB.setMapping(MappingBuilder.create().withTarget(entityB).build());

        final TwoWayRelationMember entityBRelation = TwoWayRelationMemberBuilder.create()
                .withName("b")
                .withTarget(entityB)
                .withLower(requiredCardinality)
                .withUpper(requiredCardinality)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .build();

        final TwoWayRelationMember entityARelation = TwoWayRelationMemberBuilder.create()
                .withName("a")
                .withTarget(entityA)
                .withLower(0)
                .withUpper(1)
                .withMemberType(STORED)
                .withRelationKind(ASSOCIATION)
                .build();

        entityBRelation.setPartner(entityARelation);
        entityARelation.setPartner(entityBRelation);

        entityA.getRelations().add(entityBRelation);
        entityB.getRelations().add(entityARelation);

        final ActorType actorType = ActorTypeBuilder.create()
                .withName("Actor")
                .withAccesses(asList(
                        AccessBuilder.create()
                                .withTarget(entityA)
                                .withLower(0)
                                .withUpper(-1)
                                .withName("accessToA")
                                .withCreateable(true)
                                .withUpdateable(true)
                                .build(),
                        AccessBuilder.create()
                                .withTarget(entityB)
                                .withLower(0)
                                .withUpper(-1)
                                .withName("accessToB")
                                .withCreateable(true)
                                .withUpdateable(true)
                                .build()))
                .withKind(SYSTEM)
                .build();

        final TransferObjectType accessPoint = TransferObjectTypeBuilder.create()
                .withName("AccessPoint")
                .withActorType(actorType)
                .build();

        final Model model = ModelBuilder.create()
                .withName(MODEL_NAME)
                .withElements(asList(entityA, entityB, actorType, accessPoint))
                .build();

        esmModel.addContent(model);
        esmModel.saveEsmModel();
    }

}
