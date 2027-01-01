package com.example.examplemod.core;

/**
 * A body constitution (thể chất /体质) that a cultivator can attain.
 *
 * <p>Each body type defines the requirements to unlock it (a minimum realm tier and a
 * minimum enlightenment level) and a set of passive bonuses: a power multiplier, a
 * cultivation-rate bonus, and a damage-reduction value. The default "mortal" constitution
 * ({@link com.example.examplemod.core.BodyTypes#PHAM_NHAN}) has neutral bonuses.
 *
 * <p>Body types are progressively stronger and rarer: early bodies favor a single axis
 * (power, defense, or cultivation speed), while the top-tier void body grants a broad
 * boost across all three.
 */
public record BodyType(
        String id,
        String name,
        String displayNameVN,
        String descriptionVN,
        int minRealmTier,
        double minEnlightenment,
        double powerMultiplier,
        double cultivationRateBonus,
        double defenseReduction) {

    /** Whether the given tier/enlightenment meets the requirements to learn this body. */
    public boolean isUnlocked(int realmTier, double enlightenment) {
        return realmTier >= minRealmTier && enlightenment >= minEnlightenment;
    }

    /**
     * Progress toward unlocking this body, 0..1. Enlightenment contributes the bulk;
     * realm tier contributes a smaller partial weight until the tier requirement is met.
     */
    public double unlockProgress(int realmTier, double enlightenment) {
        double eProgress = Math.min(1.0, enlightenment / Math.max(0.0001, minEnlightenment));
        double tierWeight = realmTier >= minRealmTier ? 1.0 : 0.3;
        return Math.min(1.0, eProgress * tierWeight);
    }

    public double effectivePowerMultiplier() {
        return powerMultiplier;
    }

    public double cultivationRateBonus() {
        return cultivationRateBonus;
    }

    /** Fraction of incoming damage this body reduces (0..1, before the realm-based cap). */
    public double defenseReduction() {
        return defenseReduction;
    }
}
