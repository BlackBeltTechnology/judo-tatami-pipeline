package fixture.a;

import hu.blackbelt.judo.generator.commons.annotations.TemplateHelper;

/** Test template helper, variant A (compiled into helper-a.jar by the tests). */
@TemplateHelper
public class HelperA {
    public static String helperMarker(String name) {
        return "helper-A:" + name;
    }
}
