package fixture.a;

import hu.blackbelt.judo.generator.commons.annotations.ContextAccessor;
import org.springframework.expression.spel.support.StandardEvaluationContext;

/** Test context accessor, variant A: binds the SpEL variable {@code accessorTag}. */
@ContextAccessor
public class AccessorA {
    public static void bindContext(StandardEvaluationContext context) {
        context.setVariable("accessorTag", "A");
    }
}
