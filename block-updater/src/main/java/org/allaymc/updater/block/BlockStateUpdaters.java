package org.allaymc.updater.block;

import lombok.experimental.UtilityClass;
import org.allaymc.updater.block.context.BlockUpdaterContext;
import org.cloudburstmc.nbt.NbtMap;

import java.util.ArrayList;
import java.util.List;

import static org.allaymc.updater.common.util.TagUtils.generateVersionFor;

/**
 * {@code BlockStateUpdaters} applies registered Bedrock block-state migrations to serialized
 * block NBT and exposes the latest supported schema version. Callers select a target version
 * when converting stored states, allowing one registry to retain paths for older supported
 * storage formats.
 *
 * <p>
 * Each schema contributes operations associated with its release version. The initializer
 * registers generated updater classes in ascending version order, sets the context version
 * before collecting each class's operations, and derives {@code LATEST_VERSION} from the
 * completed context. That ordering prevents a migration from applying above the target
 * selected by a caller and preserves prior transformations needed by older worlds.
 *
 * <p>
 * {@code updateBlockState} normalizes legacy or current NBT to the fields used by registered
 * block schemas, then asks the shared context to apply eligible operations. A legacy numeric
 * {@code val} and a named {@code states} compound follow the same version bound; unmatched
 * block names receive no transformation unless an explicit migration matches them.
 */
@UtilityClass
public class BlockStateUpdaters {
    /** Packed version of the newest registered block schema. */
    public static final int LATEST_VERSION;

    // Versioned block migration operations registered during class initialization.
    private static final BlockUpdaterContext CONTEXT;

    static {
        /*
         * Register each generated updater in ascending schema order because the shared
         * context stamps every operation with the active version during registration.
         * The context later filters operations against the requested target version, so
         * a misplaced entry can skip an upgrade step or expose newer properties to an
         * older-format caller. Deriving LATEST_VERSION after all registrations keeps
         * the advertised ceiling synchronized with the context used for conversion.
         */
        List<BlockStateUpdater> updaters = new ArrayList<>();
        updaters.add(BlockStateUpdaterBase.INSTANCE);
        updaters.add(BlockStateUpdater_1_10_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_12_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_13_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_14_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_16_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_16_100.INSTANCE);
        updaters.add(BlockStateUpdater_1_16_210.INSTANCE);
        updaters.add(BlockStateUpdater_1_17_30.INSTANCE);
        updaters.add(BlockStateUpdater_1_17_40.INSTANCE);
        updaters.add(BlockStateUpdater_1_18_10.INSTANCE);
        updaters.add(BlockStateUpdater_1_18_20.INSTANCE);
        updaters.add(BlockStateUpdater_1_18_30.INSTANCE);
        updaters.add(BlockStateUpdater_1_19_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_19_20.INSTANCE);
        updaters.add(BlockStateUpdater_1_19_60.INSTANCE);
        updaters.add(BlockStateUpdater_1_19_70.INSTANCE);
        updaters.add(BlockStateUpdater_1_19_80.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_10.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_20.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_30.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_40.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_50.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_60.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_70.INSTANCE);
        updaters.add(BlockStateUpdater_1_20_80.INSTANCE);
        updaters.add(BlockStateUpdater_1_21_0.INSTANCE);
        updaters.add(BlockStateUpdater_1_21_20.INSTANCE);
        updaters.add(BlockStateUpdater_1_21_30.INSTANCE);
        updaters.add(BlockStateUpdater_1_21_40.INSTANCE);
        updaters.add(BlockStateUpdater_1_21_60.INSTANCE);
        updaters.add(BlockStateUpdater_1_21_110.INSTANCE);
        updaters.add(BlockStateUpdater_1_26_30.INSTANCE);
        updaters.add(BlockStateUpdater_1_26_50.INSTANCE);
        updaters.add(BlockStateUpdater_1_26_60.INSTANCE);
        updaters.add(BlockStateUpdater_1_26_70.INSTANCE);

        var context = new BlockUpdaterContext();
        updaters.forEach(updater -> {
            context.setVersion(updater.getVersion());
            updater.registerUpdaters(context);
        });

        CONTEXT = context;
        LATEST_VERSION = context.getLatestVersion();
    }

    /**
     * Converts a serialized block tag through the migrations allowed by the requested target
     * version. Legacy tags carrying {@code val} and modern tags carrying {@code states} are
     * normalized to the fields used by the registered block schemas before the shared context
     * runs. The context applies matching operations no later than {@code updateToVersion}, then
     * returns the converted tag with its version marker.
     *
     * <p>
     * Callers should pass the version appropriate for the world or current runtime. Selecting
     * an older target excludes later schema changes, while {@code LATEST_VERSION} applies every
     * registered migration. Unrecognized block names have no schema operation unless an
     * explicit mapping matches them; this method does not validate names against a runtime
     * block registry.
     *
     * @param tag serialized block name and legacy value or named state properties
     * @param updateToVersion latest migration version to apply
     * @return converted block data carrying its resulting schema version
     */
    public static NbtMap updateBlockState(NbtMap tag, int updateToVersion) {
        var validTagBuilder = NbtMap.builder();
        validTagBuilder.putString("name", tag.getString("name"));
        if (tag.containsKey("val")) {
            validTagBuilder.putInt("val", tag.getInt("val"));
        } else {
            validTagBuilder.putCompound("states", tag.getCompound("states"));
        }

        return generateVersionFor(CONTEXT.updateStates(validTagBuilder.build(), updateToVersion));
    }
}
