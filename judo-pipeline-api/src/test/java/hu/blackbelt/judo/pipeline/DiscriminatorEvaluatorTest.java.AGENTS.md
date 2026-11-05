# `DiscriminatorEvaluatorTest.java`

Full behaviour matrix for `DiscriminatorEvaluator.evaluateExpression(String, DiscriminatorContext)` over SpEL-style `#var` expressions: `==`/`!=`, `&&`/`||` compounds, `startsWith`/`endsWith`/`contains`, null and safe-navigation checks, numeric `>` `<` `>=` `<=`, and ternaries.
Error group requires `DiscriminatorException` on invalid expression, missing context variable, null expression and null context.
Uses an inner `TestDiscriminatorContext` backed by a `Map`.