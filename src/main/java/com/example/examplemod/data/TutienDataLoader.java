package com.example.examplemod.data;

import com.example.examplemod.core.TutienRealm;
import com.mojang.logging.LogUtils;
import org.slf4j.Logger;

import java.util.List;

/**
 * Data loading and validation for the TuTien mod.
 *
 * <p>Phase 1: validates the static 36-realm table and logs a summary. Later phases
 * will load data-driven content (body types, Dao entries, sects, ...) from JSON
 * data packs via {@code ResourceManager} with lazy loading and validation.
 */
public final class TutienDataLoader {

    private static final Logger LOGGER = LogUtils.getLogger();

    private TutienDataLoader() {
    }

    public static void load(boolean clientSide) {
        validateRealms();
        LOGGER.info("[TuTien] Data validation complete: {} realms across {} groups (client={}).",
                TutienRealm.all().size(), groupCount(), clientSide);
    }

    private static void validateRealms() {
        List<TutienRealm> realms = TutienRealm.all();
        if (realms.size() != 36) {
            throw new IllegalStateException("Expected 36 realms, found " + realms.size());
        }
        for (TutienRealm realm : realms) {
            if (realm.tier() < 1 || realm.tier() > 36) {
                throw new IllegalStateException("Realm tier out of range: " + realm.tier());
            }
            if (realm.powerMultiplier() <= 0) {
                throw new IllegalStateException("Invalid power multiplier for " + realm.name());
            }
            if (realm.subTiers().size() != 3) {
                throw new IllegalStateException("Realm " + realm.name() + " must have 3 sub-tiers");
            }
        }
    }

    private static int groupCount() {
        return java.util.Arrays.stream(TutienRealm.Group.values()).count();
    }
}
