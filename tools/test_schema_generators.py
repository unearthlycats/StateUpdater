import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch


TOOL_DIRECTORY = Path(__file__).resolve().parent
PROJECT_DIRECTORY = TOOL_DIRECTORY.parent
sys.dont_write_bytecode = True
sys.path.insert(0, str(TOOL_DIRECTORY))

import block_scheme_to_code
import item_scheme_to_code


class SchemaGeneratorTest(unittest.TestCase):
    def test_block_12670_schema_generates_deterministic_byte_defaults(self):
        schema_path = PROJECT_DIRECTORY / "schemas" / "1.26.70" / "block" / "0371_1.26.60_to_1.26.70.json"
        schema = block_scheme_to_code.load_schema(str(schema_path))
        version = block_scheme_to_code.get_version(str(schema_path))

        self.assertEqual((1, 26, 70), version)
        self.assertEqual(
            {
                "minecraft:powered_repeater": {"locked": {"byte": 0}},
                "minecraft:scaffolding": {"bottom": {"byte": 0}},
                "minecraft:unpowered_repeater": {"locked": {"byte": 0}},
            },
            schema["addedProperties"],
        )
        generated = block_scheme_to_code.generate_class(schema, version, "BlockStateUpdater_1_26_70")

        self.assertEqual(
            generated,
            block_scheme_to_code.generate_class(schema, version, "BlockStateUpdater_1_26_70"),
        )
        generated_path = (
            PROJECT_DIRECTORY
            / "block-updater"
            / "src"
            / "main"
            / "java"
            / "org"
            / "allaymc"
            / "updater"
            / "block"
            / "BlockStateUpdater_1_26_70.java"
        )
        self.assertEqual(generated_path.read_text(encoding="utf-8"), generated)
        self.assertIn('context.addProperty("minecraft:powered_repeater", "locked", (byte) 0);', generated)
        self.assertIn('context.addProperty("minecraft:scaffolding", "bottom", (byte) 0);', generated)
        self.assertIn('context.addProperty("minecraft:unpowered_repeater", "locked", (byte) 0);', generated)

    def test_item_12670_schema_generates_deterministic_rename(self):
        schema_path = PROJECT_DIRECTORY / "schemas" / "1.26.70" / "item" / "0301_1.26.60_to_1.26.70.json"
        schema = item_scheme_to_code.load_schema(str(schema_path))
        version = item_scheme_to_code.get_version(str(schema_path))

        self.assertEqual((1, 26, 70), version)
        self.assertEqual(
            {"minecraft:record_flurry": "minecraft:music_disc_flurry"},
            schema["renamedIds"],
        )
        generated = item_scheme_to_code.generate_class(schema, version, "ItemStateUpdater_1_26_70")

        self.assertEqual(
            generated,
            item_scheme_to_code.generate_class(schema, version, "ItemStateUpdater_1_26_70"),
        )
        generated_path = (
            PROJECT_DIRECTORY
            / "item-updater"
            / "src"
            / "main"
            / "java"
            / "org"
            / "allaymc"
            / "updater"
            / "item"
            / "ItemStateUpdater_1_26_70.java"
        )
        self.assertEqual(generated_path.read_text(encoding="utf-8"), generated)
        self.assertIn(
            'context.renameId("minecraft:record_flurry", "minecraft:music_disc_flurry");',
            generated,
        )

    def test_block_registration_is_ordered_and_idempotent(self):
        with tempfile.TemporaryDirectory() as temporary_directory:
            registry_path = Path(temporary_directory) / "BlockStateUpdaters.java"
            registry_path.write_text(
                "        updaters.add(BlockStateUpdater_1_26_50.INSTANCE);\n"
                "        updaters.add(BlockStateUpdater_1_26_60.INSTANCE);\n",
                encoding="utf-8",
            )
            with patch.object(block_scheme_to_code, "REGISTRY_PATH", registry_path):
                generated = block_scheme_to_code.register_updater(
                    (1, 26, 70),
                    "BlockStateUpdater_1_26_70",
                )
                registry_path.write_text(generated, encoding="utf-8")
                repeated = block_scheme_to_code.register_updater(
                    (1, 26, 70),
                    "BlockStateUpdater_1_26_70",
                )

        self.assertEqual(generated, repeated)
        self.assertLess(
            generated.index("BlockStateUpdater_1_26_60.INSTANCE"),
            generated.index("BlockStateUpdater_1_26_70.INSTANCE"),
        )

    def test_gradle_versions_advance_without_losing_revision_suffixes(self):
        with tempfile.TemporaryDirectory() as temporary_directory:
            properties_path = Path(temporary_directory) / "gradle.properties"
            properties_path.write_text(
                "block-updater.version=1.26.60-R2-SNAPSHOT\n"
                "item-updater.version=1.26.60-R2-SNAPSHOT\n"
                "common.version=0.1.1\n",
                encoding="utf-8",
            )
            with patch.object(block_scheme_to_code, "GRADLE_PROPERTIES_PATH", properties_path):
                block_properties = block_scheme_to_code.update_gradle_version((1, 26, 70))
            properties_path.write_text(block_properties, encoding="utf-8")
            with patch.object(item_scheme_to_code, "GRADLE_PROPERTIES_PATH", properties_path):
                updated_properties = item_scheme_to_code.update_gradle_version((1, 26, 70))

        self.assertIn("block-updater.version=1.26.70-R2-SNAPSHOT", updated_properties)
        self.assertIn("item-updater.version=1.26.70-R2-SNAPSHOT", updated_properties)
        self.assertIn("common.version=0.1.1", updated_properties)

    def test_item_registration_is_ordered_and_idempotent(self):
        with tempfile.TemporaryDirectory() as temporary_directory:
            registry_path = Path(temporary_directory) / "ItemStateUpdaters.java"
            registry_path.write_text(
                "        updaters.add(ItemStateUpdater_1_26_60.INSTANCE);\n",
                encoding="utf-8",
            )
            with patch.object(item_scheme_to_code, "REGISTRY_PATH", registry_path):
                generated = item_scheme_to_code.register_updater(
                    (1, 26, 70),
                    "ItemStateUpdater_1_26_70",
                )
                registry_path.write_text(generated, encoding="utf-8")
                repeated = item_scheme_to_code.register_updater(
                    (1, 26, 70),
                    "ItemStateUpdater_1_26_70",
                )

        self.assertEqual(generated, repeated)
        self.assertLess(
            generated.index("ItemStateUpdater_1_26_60.INSTANCE"),
            generated.index("ItemStateUpdater_1_26_70.INSTANCE"),
        )


if __name__ == "__main__":
    unittest.main()
