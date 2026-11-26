package fixture.b;

import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;

/** Test template helper, variant B (compiled into helper-b.jar by the tests). */
@TemplateHelper
public class HelperB {
    public static String helperMarker(String name) {
        return "helper-B:" + name;
    }
}
