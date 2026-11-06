# `PsmTestModel.java`

Builds the shared PSM fixture consumed by `PsmDefaultWorkflowTest`, and saves it
via `psmModel.savePsmModel()`.

## Exports

- `MODEL_NAME = "test"`
- `FILE_LOCATION = "target/test-classes/psm/test-psm.model"`
- `createPsmModelelAndSave()` — throws `IOException`,
  `PsmModel.PsmValidationException`. The misspelling in the method name is
  load-bearing: callers import it statically as written.

## Model content

Built with `buildPsmModel().uri(URI.createURI(FILE_LOCATION))`, then one
`newModelBuilder()` model named `test` holding:

- Types — `string` (`StringType`, maxLength 256), `int` (`NumericType`,
  precision 6, scale 0), `bool` (`BooleanType`), `object` (`CustomType`).
- Measures — unit `u`, measure `measure`, `measuredType` storing in `u` with
  precision 5, scale 3.
- Inheritance — `abstractEntity1` and `abstractEntity2` both abstract, multiply
  inherited by `entity1`; a three-deep chain `entity2` → `entity3` → `entity4`.
- Attributes on `entity1` — `a1` string required, `a2` custom, `a3` bool,
  `a4` int required and identifier, `a5` measured.
- Relations — `association` (1..1 → `entity4`), partnered pair
  `associationPartner1` (0..* → `entity4`) / `associationPartner2` (0..1 →
  `entity1`) wired in both directions, and `containment` (0..* → `entity3`).
  `entity1` owns `association`, `associationPartner1`, `containment`; `entity4`
  owns `associationPartner2`.

Every element listed above is added to the model's `withElements(...)` list —
an entity or type left out of that list is not serialized and the downstream
workflow run sees a different model than the builder describes.
