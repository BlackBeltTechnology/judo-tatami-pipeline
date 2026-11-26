package fixture.b;

import hu.blackbelt.judo.generator.commons.annotations.ContextAccessor;
import org.springframework.expression.spel.support.StandardEvaluationContext;

/** Test context accessor, variant B: binds the SpEL variable {@code accessorTag}. */
@ContextAccessor
public class AccessorB {
    public static void bindContext(StandardEvaluationContext context) {
        context.setVariable("accessorTag", "B");
    }
}
