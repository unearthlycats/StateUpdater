# StateUpdater

![Block Updater](https://img.shields.io/maven-central/v/org.allaymc.stateupdater/block-updater?label=block-updater)
![Item Updater](https://img.shields.io/maven-central/v/org.allaymc.stateupdater/item-updater?label=item-updater)

StateUpdater applies versioned Minecraft: Bedrock Edition block and item state migrations to serialized NBT. The block,
item, and shared utility code are independent Gradle modules; generated migration classes are backed by pinned schema
files and can be consumed without the AllayMC server source tree.

The registered block and item histories currently include migration endpoints through Bedrock 1.26.70. Coverage is
limited to transformations present in the registered schemas: this does not certify complete Bedrock palettes, runtime
registries, or every intermediate release. The 1.26.70 schemas cover the 1.26.60-to-1.26.70 changes documented below.

### Usage

```kotlin
repositories {
    mavenCentral()
}

dependencies {
    // block-updater
    implementation("org.allaymc.stateupdater:block-updater:<version>")
    // item-updater
    implementation("org.allaymc.stateupdater:item-updater:<version>")
}
```

#### Update Item

```java
// Update legacy items to new latest items (example for update jungle planks)
NbtMap updatedNbt = ItemStateUpdaters.updateItemState(
        NbtMap.builder()
                .putString("Id", "5")
                .putInt("Damage", 3) // You can use int, short, long and byte
                .build(),
        ItemStateUpdaters.LATEST_VERSION
);

// or update new items to latest
NbtMap updatedNbt = ItemStateUpdaters.updateItemState(
        NbtMap.builder()
                .putString("Name", "minecraft:coal")
                .putInt("Damage", 1) // You can use int, short, long and byte
                .build(),
        ItemStateUpdaters.LATEST_VERSION
);
```

#### Update Block

```java
// Update legacy block
NbtMap updatedNbt = BlockStateUpdaters.updateBlockState(
        NbtMap.builder()
                .putString("name", "minecraft:stone")
                .putInt("val", 1) // You can use int, short, long and byte
                .build(),
        BlockStateUpdaters.LATEST_VERSION
);

// or update block
NbtMap updatedNbt = BlockStateUpdaters.updateBlockState(
        NbtMap.builder()
                .putString("name", "minecraft:anvil")
                .putCompound("states", NbtMap.builder()
                        .putString("damage", "very_damaged")
                        .putInt("direction", 3)
                        .build())
                .build(),
        BlockStateUpdaters.LATEST_VERSION
);
```

## Generating updaters

The generators in `tools/` require Python 3.9 or newer and use only the standard library. Run the following commands from the repository root. On systems without the Windows `py` launcher, use `python3` instead.

### Item schemas

```shell
py tools/item_scheme_to_code.py "https://github.com/opencollab-incubator/BedrockItemUpgradeSchema/blob/master/id_meta_upgrade_schema/0261_1.26.10_to_1.26.20.json"
```

### Block schemas

```shell
py tools/block_scheme_to_code.py "https://github.com/opencollab-incubator/BedrockBlockUpgradeSchema/blob/master/0351_1.26.40_to_1.26.50.json"
```

Both scripts accept GitHub `blob`/`raw` URLs, direct HTTP(S) JSON URLs, or local JSON paths. GitHub file links are converted to raw download URLs automatically. Omit the argument to enter a URL interactively:

```shell
py tools/item_scheme_to_code.py
py tools/block_scheme_to_code.py
```

For a local file, keep the original versioned filename:

```shell
py tools\item_scheme_to_code.py "C:\schemas\0271_1.26.20_to_1.26.40.31_beta.json"
py tools\block_scheme_to_code.py "C:\schemas\0351_1.26.40_to_1.26.50.json"
```

### Version and generated files

The target version comes from the filename after `_to_`, using the format `<major>.<minor>.<patch>[.<build>][_<suffix>].json`. Build numbers and suffixes are omitted from the Java class and Gradle version: `1.26.40.31_beta` becomes `1.26.40`.

Each run performs these steps:

1. Downloads or reads the JSON and validates its structure, value types and mapping references before writing files.
2. Creates the complete Java class with imports, `INSTANCE`, the version constructor, `registerUpdaters`, and an automatic-generation comment.
3. Registers the class in version order, without adding duplicate registrations.
4. Updates the corresponding property in `gradle.properties`, preserving its revision suffix, for example `1.26.20-R1` -> `1.26.40-R1`.

| Generator                 | Generated class directory                                                                              | Registration file                               | Gradle property         |
|---------------------------|--------------------------------------------------------------------------------------------------------|-------------------------------------------------|-------------------------|
| `item_scheme_to_code.py`  | `item-updater/src/main/java/org/allaymc/updater/item/ItemStateUpdater_<major>_<minor>_<patch>.java`    | `ItemStateUpdaters.java` in the same directory  | `item-updater.version`  |
| `block_scheme_to_code.py` | `block-updater/src/main/java/org/allaymc/updater/block/BlockStateUpdater_<major>_<minor>_<patch>.java` | `BlockStateUpdaters.java` in the same directory | `block-updater.version` |

Running the generator again for the same normalized version replaces the generated class. Multiple input schemas targeting that version are not merged. Change the source JSON and regenerate instead of editing generated Java files manually. Output paths are resolved relative to the scripts, so they also work when invoked from another directory.

## Modules and migration behavior

| Module | Purpose | Published artifact |
|---|---|---|
| `common` | Shared versioned migration context, NBT editing helpers, and utilities | `org.allaymc.stateupdater:common` |
| `block-updater` | Block-state schema operations and block NBT conversion API | `org.allaymc.stateupdater:block-updater` |
| `item-updater` | Item identifier and metadata schema operations and item NBT conversion API | `org.allaymc.stateupdater:item-updater` |

`BlockStateUpdaters` and `ItemStateUpdaters` register their generated migrations in ascending version order. A caller
passes the target version to the corresponding `update*State` method; migrations newer than that target are excluded.
Passing `LATEST_VERSION` applies all registered operations. Historical inputs require the applicable earlier operations
to remain registered so that multi-step paths can reach the requested target. Unknown identifiers do not establish that
the resulting state is valid in a server registry.

The registered schema targets are migration checkpoints, not a promise that every Bedrock patch has a schema:

* Blocks: 1.10.0, 1.12.0, 1.13.0, 1.14.0, 1.16.0, 1.16.100, 1.16.210, 1.17.30, 1.17.40,
  1.18.10, 1.18.20, 1.18.30, 1.19.0, 1.19.20, 1.19.60, 1.19.70, 1.19.80, 1.20.0, 1.20.10,
  1.20.20, 1.20.30, 1.20.40, 1.20.50, 1.20.60, 1.20.70, 1.20.80, 1.21.0, 1.21.20, 1.21.30,
  1.21.40, 1.21.60, 1.21.110, 1.26.30, 1.26.50, 1.26.60, and 1.26.70.
* Items: 1.6.0, 1.12.0, 1.16.100, 1.16.200, 1.17.30, 1.18.0, 1.18.10, 1.18.30, 1.19.30,
  1.19.70, 1.19.80, 1.20.0, 1.20.10, 1.20.20, 1.20.30, 1.20.50, 1.20.60, 1.20.70, 1.20.80,
  1.21.0, 1.21.20, 1.21.30, 1.21.40, 1.21.50, 1.21.100, 1.21.110, 1.26.20, 1.26.40,
  1.26.50, 1.26.60, and 1.26.70.

The base updater also handles legacy formats but is not a schema target in these lists. The latest block and item
migration classes are both 1.26.70, and their pinned schemas describe only the 1.26.60-to-1.26.70 transformations.
Versions without a registered target or verified schema are not implied to have complete migration coverage. Confirm
the schema files and generated code before relying on a particular stored-data migration.

## Build and tests

Use Java 21 and Python 3.9 or newer. Python generator tests use only the standard library.

```shell
# Windows
gradlew.bat build
gradlew.bat :block-updater:test :item-updater:test :common:test
py -3 -m unittest discover -s tools -v

# Linux or macOS
./gradlew build
./gradlew :block-updater:test :item-updater:test :common:test
python3 -m unittest discover -s tools -v
```

The Gradle build compiles all three modules and runs available JUnit tests; `common` currently has no test sources. To verify publication locally without deploying
to Maven Central, run `gradlew.bat publishToMavenLocal` (or `./gradlew publishToMavenLocal`) and inspect the artifacts
under the local Maven repository. Local publication is unsigned; other publication tasks retain the configured signing
requirement. The public updater APIs use `common` and NBT types, so both dependencies are declared as API dependencies;
Jackson remains an implementation dependency of the updater modules.

## Adding a migration version

1. Obtain the authoritative block or item upgrade schema and verify its source revision, target version, and migration
   contents. Do not copy a previous schema and relabel it as a new release.
2. Keep the original versioned schema filename and place the input under `schemas/<target-version>/<block-or-item>/`.
   Pin the source revision in the change documentation or commit message.
3. Run the matching generator with that local schema path from the repository root. The script generates the Java class,
   inserts it in version order, and updates the matching Gradle property while retaining its release suffix.
4. Review the schema, generated class, registry order, and version metadata together. Then run generator tests, module
   tests, and the full Gradle build.

For the checked-in 1.26.70 files, run:

```shell
py -3 tools\block_scheme_to_code.py "schemas\1.26.70\block\0371_1.26.60_to_1.26.70.json"
py -3 tools\item_scheme_to_code.py "schemas\1.26.70\item\0301_1.26.60_to_1.26.70.json"
```

On Linux or macOS, replace `py -3` with `python3` and use forward slashes in paths. The Python tests check that
generation matches the checked-in classes and that version registration and Gradle suffix updates are repeatable.

### Minecraft 1.26.70 schemas

The checked-in 1.26.70 migrations use the upstream 1.26.60-to-1.26.70 schema files, pinned by their source commits. The block schema adds the `locked` repeater properties and `bottom` scaffolding property with byte value zero; the item schema renames `minecraft:record_flurry` to `minecraft:music_disc_flurry`.

* Block schema: [`0371_1.26.60_to_1.26.70.json`](schemas/1.26.70/block/0371_1.26.60_to_1.26.70.json), from [BedrockBlockUpgradeSchema commit `0686edd229b93e9318579ce819d031eb8319a33b`](https://github.com/opencollab-incubator/BedrockBlockUpgradeSchema/commit/0686edd229b93e9318579ce819d031eb8319a33b).
* Item schema: [`0301_1.26.60_to_1.26.70.json`](schemas/1.26.70/item/0301_1.26.60_to_1.26.70.json), from [BedrockItemUpgradeSchema commit `146507e04e03c75751ffb14eaa8b8ac832b9a754`](https://github.com/opencollab-incubator/BedrockItemUpgradeSchema/commit/146507e04e03c75751ffb14eaa8b8ac832b9a754).

Both generator inputs are stored locally so regeneration does not depend on a mutable upstream branch. The source commit contains the exact migration file and its schema target; the generators validate each file before updating Java classes and version registrations.

## Publishing

The project uses the Maven coordinates `org.allaymc.stateupdater:<module>:<version>`. The current development
versions are `1.26.70-R2-SNAPSHOT` for both updater modules and `0.1.1` for the unchanged common module. The intended
stable version for these 1.26.70 migration classes is `1.26.70-R2`; do not publish the snapshot as a stable release.
Maven Central publication requires the existing Sonatype credentials, signing configuration, and release approval.
The current SCM metadata and publication workflow intentionally identify the official `AllayMC/StateUpdater`
repository; update both to the authorized destination repository before enabling publication from a new fork. The
`org.allaymc.stateupdater` Maven group also requires authorization from its owner.

Keep `common.version` at its published release version while `common` is unchanged. The CI workflow checks the exact
version's POM on Maven Central before publishing: an existing version is skipped, and a missing version is automatically
published and awaited before the block and item updaters are uploaded. Network errors and unexpected HTTP responses fail
the workflow instead of being treated as a missing version. Publishing runs on the same branch are serialized.

To release a changed `common` module, increment `common.version` to a new release version without `-SNAPSHOT` and push to
`master`. Keep the block and item updater versions suffixed with `-SNAPSHOT` during development. Their existing publication
behavior is unchanged; formal updater releases still require confirmation in the Central Portal.

## Preparing a standalone GitHub repository

The source directory may be published as a new repository without creating or publishing it during local development.
Suggested repository name: `StateUpdater`. Suggested description: “Versioned Minecraft: Bedrock Edition block and item
NBT state migrations.” Preserve the LGPL-3.0 license, upstream attribution, and schema provenance when creating the
repository. Because this source directory has no Git metadata, these commands create a new history rather than claiming
an unverifiable upstream commit ancestry.

After creating an empty repository on GitHub, replace `OWNER` below with its owner and run from this directory:

```shell
git init -b master
git add -A
git commit -m "Prepare standalone StateUpdater 1.26.70 fork"
git remote add origin "https://github.com/OWNER/StateUpdater.git"
git remote add upstream https://github.com/AllayMC/StateUpdater.git
git push -u origin master
```

Do not run these commands until repository creation and publication are explicitly authorized. Review the staged files
before the initial commit, especially generated build output and local-only files.

## Acknowledgements

* [BedrockItemUpgradeSchema](https://github.com/pmmp/BedrockItemUpgradeSchema)
* [BedrockBlockUpgradeSchema](https://github.com/pmmp/BedrockBlockUpgradeSchema)
* [BlockStateUpdater](https://github.com/CloudburstMC/BlockStateUpdater)
