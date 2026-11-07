# `ModelSizeProfile.java`

Immutable sizing knob: entity count, attributes/entity, relations/entity, inheritance depth.
Exports constants `SMALL` (10/5/2/1), `MEDIUM` (100/10/5/2), `LARGE` (500/15/8/3), `XLARGE` (1000/20/10/4), plus `forEntityCount(int)` deriving attrs/rels/depth by entity count, and `getLabel()` returning the report key `e<n>_a<n>_r<n>_d<n>`.
Constructor rejects `entityCount <= 0` and any negative dimension with `IllegalArgumentException`.