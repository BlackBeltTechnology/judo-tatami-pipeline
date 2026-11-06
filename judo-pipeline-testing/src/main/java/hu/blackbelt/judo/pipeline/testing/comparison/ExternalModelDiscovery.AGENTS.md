# `ExternalModelDiscovery.java`

Locates ESM `*.model` files on disk so comparison runs can be driven from real
project models instead of fixtures. Constructible from `List<Path>`, a single
`Path`, or a `File`.

- **`discover()`** returns an unmodifiable `List<DiscoveredModel>`, never null.
- **Nested `DiscoveredModel`** — builder-built value with `getName()`,
  `getPath()`, `getFilename()`.
- **`BASEDIR_PROPERTY = "pipeline.comparison.basedir"`** — comma-separated extra
  directories read from system properties and appended to the constructor dirs.
  Constructor dirs win: property-sourced models are added with `putIfAbsent`.
- **Descent rule.** A directory that directly contains `.model` files is
  collected and NOT descended into. Only a directory with no `.model` files is
  recursed. Subdirectories named `target`, `application`, `node_modules`,
  `.git`, `.mvn` are never entered.
- **Fault tolerance is the contract.** Missing or non-directory paths, IO errors
  while listing, unreadable files and zero-byte files are logged and skipped —
  `discover()` does not throw. A caller cannot distinguish "absent" from
  "unreadable" except via the log.
- **Name derivation.** Filename minus its extension, minus a trailing `-esm`,
  `-psm`, `-asm` or `-jsl` suffix. Names are deduplicated across all base
  directories, first occurrence wins — two projects holding `order-esm.model`
  yield one entry.
