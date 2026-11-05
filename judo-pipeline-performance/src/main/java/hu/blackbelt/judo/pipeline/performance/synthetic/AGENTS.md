# AGENTS.md — `hu.blackbelt.judo.pipeline.performance.synthetic`

Sizing knobs and the XMI writer that fabricate benchmark input models on demand.

| File | Purpose |
|---|---|
| `ModelSizeProfile.java` | Immutable sizing knob — constants `SMALL`/`MEDIUM`/`LARGE`/`XLARGE`, `forEntityCount(int)`, `getLabel()` `e<n>_a<n>_r<n>_d<n>` → see `ModelSizeProfile.java.AGENTS.md` |
| `SyntheticModelGenerator.java` | `generateEsmModel`/`generatePsmModel`/`generateAll` write XMI per `ModelSizeProfile`; cyclic models, structurally valid XMI only → see `SyntheticModelGenerator.java.AGENTS.md` |
