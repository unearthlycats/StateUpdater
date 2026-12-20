package org.allaymc.updater.item;

import lombok.experimental.UtilityClass;
import org.allaymc.updater.item.context.ItemUpdaterContext;
import org.cloudburstmc.nbt.NbtMap;

import java.util.ArrayList;
import java.util.List;

/**
 * {@code ItemStateUpdaters} applies versioned Bedrock item migrations to serialized item NBT
 * and exposes the latest supported migration version. Callers choose a target version when
 * converting stored items, preserving paths for older supported formats.
 *
 * <p>
 * Each generated schema can rename identifiers or remap metadata, and one item can pass through
 * several historical releases. The initializer registers updater classes in ascending version
 * order, sets the context version before adding operations, and derives {@code LATEST_VERSION}
 * from the completed context. The shared context consequently excludes operations newer than a
 * caller's target instead of requiring a separate updater instance for every stored release.
 *
 * <p>
 * {@code updateItemState} delegates item NBT to that versioned context. Schema matches control
 * which identifiers and metadata change; unmatched data remains outside those transformations.
 * The updater does not confirm that a migrated identifier has a runtime item registration.
 *
 * @author IWareQ
 */
@UtilityClass
public class ItemStateUpdaters {
    /** Packed version of the newest registered item schema. */
    public static final int LATEST_VERSION;

    // Versioned item migration operations registered during class initialization.
    private static final ItemUpdaterContext CONTEXT;

    static {
        /*
         * Register each generated updater in ascending schema order because the shared
         * context stamps every operation with the active version during registration.
         * The context filters operations against each caller's requested target, so
         * assigning an operation to the wrong version can skip a required migration or
         * apply newer item names to an older target. LATEST_VERSION is derived only after
         * the complete ordered sequence has been installed in the conversion context.
         */
        List<ItemStateUpdater> updaters = new ArrayList<>();
        updaters.add(ItemStateUpdaterBase.INSTANCE);
        updaters.add(ItemStateUpdater_1_6_0.INSTANCE);
        updaters.add(ItemStateUpdater_1_12_0.INSTANCE);
        updaters.add(ItemStateUpdater_1_16_100.INSTANCE);
        updaters.add(ItemStateUpdater_1_16_200.INSTANCE);
        updaters.add(ItemStateUpdater_1_17_30.INSTANCE);
        updaters.add(ItemStateUpdater_1_18_0.INSTANCE);
        updaters.add(ItemStateUpdater_1_18_10.INSTANCE);
        updaters.add(ItemStateUpdater_1_18_30.INSTANCE);
        updaters.add(ItemStateUpdater_1_19_30.INSTANCE);
        updaters.add(ItemStateUpdater_1_19_70.INSTANCE);
        updaters.add(ItemStateUpdater_1_19_80.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_0.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_10.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_20.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_30.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_50.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_60.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_70.INSTANCE);
        updaters.add(ItemStateUpdater_1_20_80.INSTANCE);
        updaters.add(ItemStateUpdater_1_21_0.INSTANCE);
        updaters.add(ItemStateUpdater_1_21_20.INSTANCE);
        updaters.add(ItemStateUpdater_1_21_30.INSTANCE);
        updaters.add(ItemStateUpdater_1_21_40.INSTANCE);
        updaters.add(ItemStateUpdater_1_21_50.INSTANCE);
        updaters.add(ItemStateUpdater_1_21_100.INSTANCE);
        updaters.add(ItemStateUpdater_1_21_110.INSTANCE);
        updaters.add(ItemStateUpdater_1_26_20.INSTANCE);
        updaters.add(ItemStateUpdater_1_26_40.INSTANCE);
        updaters.add(ItemStateUpdater_1_26_50.INSTANCE);
        updaters.add(ItemStateUpdater_1_26_60.INSTANCE);
        updaters.add(ItemStateUpdater_1_26_70.INSTANCE);

        var context = new ItemUpdaterContext();
        updaters.forEach(updater -> {
            context.setVersion(updater.getVersion());
            updater.registerUpdaters(context);
        });

        CONTEXT = context;
        LATEST_VERSION = context.getLatestVersion();
    }

    /**
     * Converts item NBT through the migrations allowed by the requested target version.
     * The context applies matching operations in registered version order and leaves
     * identifiers or metadata unmatched by those schemas unchanged. The returned NBT
     * retains the input shape because item schemas edit only their declared fields.
     *
     * <p>
     * Callers should pass the storage format's supported target; {@code LATEST_VERSION}
     * applies the complete registered sequence, while an older target excludes later
     * migrations. This method does not verify that a migrated identifier exists in an
     * item registry, so deserialization must still handle missing runtime registrations.
     *
     * @param tag serialized item identifier, metadata, and any additional item data
     * @param updateToVersion latest migration version to apply
     * @return migrated item data, or the input when no registered operation matches
     */
    public static NbtMap updateItemState(NbtMap tag, int updateToVersion) {
        return CONTEXT.updateStates(tag, updateToVersion);
    }
}
