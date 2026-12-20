package org.allaymc.updater.item;

import org.cloudburstmc.nbt.NbtMap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * {@code ItemStateUpdaterTest} exercises legacy item conversion and schema-versioned migrations.
 *
 * @author IWareQ
 */
class ItemStateUpdaterTest {
    @Test
    void remap_meta_for_coal() {
        var result = ItemStateUpdaters.updateItemState(
                NbtMap.builder()
                        .putString("Name", "minecraft:coal")
                        .putInt("Damage", 1)
                        .build(),
                ItemStateUpdaters.LATEST_VERSION
        );

        assertEquals("minecraft:charcoal", result.getString("Name"));
        assertEquals(0, result.getInt("Damage"));
    }

    @Test
    void unknown_remap_meta_for_coal() {
        var oldCoal = NbtMap.builder()
                .putString("Name", "minecraft:coal")
                .putInt("Damage", 2)
                .build();
        var newCoal = ItemStateUpdaters.updateItemState(oldCoal, ItemStateUpdaters.LATEST_VERSION);
        assertEquals(oldCoal, newCoal);
    }

    @Test
    void rename_id_for_record_creator() {
        var result = ItemStateUpdaters.updateItemState(
                NbtMap.builder()
                        .putString("Name", "minecraft:record_creator_music_box")
                        .build(),
                ItemStateUpdaters.LATEST_VERSION
        );

        assertEquals("minecraft:music_disc_creator_music_box", result.getString("Name"));
    }

    @Test
    void rename_id_for_grass() {
        var result = ItemStateUpdaters.updateItemState(
                NbtMap.builder()
                        .putString("Name", "minecraft:grass")
                        .build(),
                ItemStateUpdaters.LATEST_VERSION
        );

        assertEquals("minecraft:grass_block", result.getString("Name"));
    }

    @Test
    void remap_meta_for_stone() {
        assertDoesNotThrow(() -> {
            ItemStateUpdaters.updateItemState(
                    NbtMap.builder()
                            .putString("Name", "minecraft:stone")
                            .putInt("Damage", 0)
                            .build(),
                    ItemStateUpdaters.LATEST_VERSION
            );
        });
    }

    @Test
    void int_and_short_meta() {
        var resultInt = ItemStateUpdaters.updateItemState(
                NbtMap.builder()
                        .putString("Name", "minecraft:coal")
                        .putInt("Damage", 1)
                        .build(),
                ItemStateUpdaters.LATEST_VERSION
        );

        assertEquals("minecraft:charcoal", resultInt.getString("Name"));
        assertEquals(0, resultInt.getInt("Damage"));

        var resultShort = ItemStateUpdaters.updateItemState(
                NbtMap.builder()
                        .putString("Name", "minecraft:coal")
                        .putShort("Damage", (short) 1)
                        .build(),
                ItemStateUpdaters.LATEST_VERSION
        );

        assertEquals("minecraft:charcoal", resultShort.getString("Name"));
        assertEquals(0, resultShort.getShort("Damage"));
    }

    @Test
    void remap_meta_for_frostbite_spawn_egg() {
        var result = ItemStateUpdaters.updateItemState(
                NbtMap.builder()
                        .putString("Name", "minecraft:spawn_egg")
                        .putInt("Damage", 155)
                        .build(),
                ItemStateUpdater_1_26_60.INSTANCE.getVersion()
        );

        assertEquals("minecraft:frostbite_spawn_egg", result.getString("Name"));
        assertEquals(0, result.getInt("Damage"));
    }

    /**
     * Migrates the 1.26.60 music-disc identifier using the 1.26.70 schema. A current identifier
     * and an unknown identifier must remain unchanged, and an older target must not rename it.
     */
    @Test
    void migratesFlurryRecordAndPreservesCurrentOrUnknownIds() {
        var oldItem = NbtMap.builder()
                .putString("Name", "minecraft:record_flurry")
                .putByte("Count", (byte) 2)
                .putShort("Damage", (short) 6)
                .putCompound("tag", NbtMap.builder()
                        .putString("custom_value", "preserved")
                        .build())
                .build();
        var itemAt12660 = ItemStateUpdaters.updateItemState(
                oldItem,
                ItemStateUpdater_1_26_60.INSTANCE.getVersion()
        );
        var migrated = ItemStateUpdaters.updateItemState(itemAt12660, ItemStateUpdaters.LATEST_VERSION);
        var migratedDirectly = ItemStateUpdaters.updateItemState(oldItem, ItemStateUpdaters.LATEST_VERSION);
        var currentItem = NbtMap.builder()
                .putString("Name", "minecraft:music_disc_flurry")
                .build();
        var unknownItem = NbtMap.builder()
                .putString("Name", "example:unregistered_item")
                .putShort("Damage", (short) 4)
                .build();

        assertEquals("minecraft:music_disc_flurry", migrated.getString("Name"));
        assertEquals((byte) 2, migrated.getByte("Count"));
        assertEquals((short) 6, migrated.getShort("Damage"));
        assertEquals("preserved", migrated.getCompound("tag").getString("custom_value"));
        assertEquals(migratedDirectly, migrated);
        assertEquals(migrated, ItemStateUpdaters.updateItemState(oldItem, ItemStateUpdaters.LATEST_VERSION));
        assertEquals(migrated, ItemStateUpdaters.updateItemState(migrated, ItemStateUpdaters.LATEST_VERSION));
        assertEquals(currentItem, ItemStateUpdaters.updateItemState(currentItem, ItemStateUpdaters.LATEST_VERSION));
        assertEquals(unknownItem, ItemStateUpdaters.updateItemState(unknownItem, ItemStateUpdaters.LATEST_VERSION));
        assertEquals(
                "minecraft:record_flurry",
                ItemStateUpdaters.updateItemState(oldItem, ItemStateUpdater_1_26_60.INSTANCE.getVersion()).getString("Name")
        );
        assertEquals(ItemStateUpdater_1_26_70.INSTANCE.getVersion(), ItemStateUpdaters.LATEST_VERSION);
    }
}