package com.example.examplemod.core;

import net.minecraft.nbt.Tag;
import net.minecraft.nbt.CompoundTag;

/**
 * Per-player cultivation state (trạng thái tu tiên) - the server-side source of truth.
 *
 * <p>Fields:
 * <ul>
 *   <li>{@code realmTier} 1..36 (0 = mortal, not yet in any realm)</li>
 *   <li>{@code realmProgress} 0..1 progress toward the next realm</li>
 *   <li>{@code qi} current spiritual power (vực lực)</li>
 *   <li>{@code cultivationRate} qi gain per tick multiplier (affinity / truyền thừa / truyền linh)</li>
 *   <li>{@code enlightenment} 0..1 enlightenment (minh họa) progress toward Dao heart breakthroughs</li>
 *   <li>{@code karma} accumulated karma (nghiệp lực) - negative values attract tribulations more</li>
 *   <li>{@code ascensions} number of successful ascensions (phi thăng)</li>
 *   <li>{@code bodyType} the player's体质 (body constitution) id, or empty</li>
 * </ul>
 *
 * <p>Networking: the client keeps a shadow copy (client-side cache) for HUD/effects;
 * all mutation happens on the server and is pushed via {@code TutienNetwork}.
 */
public class CultivationState {

    public static final int MAX_REALM_TIER = TutienRealm.all().size();

    private int realmTier = 0;
    private double realmProgress = 0.0;
    private double qi = 0.0;
    private double cultivationRate = 1.0;
    private double enlightenment = 0.0;
    private double karma = 0.0;
    private int ascensions = 0;
    private String bodyType = "";
    private double bodyProgress = 0.0;

    // ---- Realm progression ----

    public TutienRealm currentRealm() {
        return TutienRealm.byTier(realmTier).orElse(TutienRealm.FIRST);
    }

    public boolean isMortal() {
        return realmTier <= 0;
    }

    public boolean isAtTop() {
        return realmTier >= MAX_REALM_TIER;
    }

    /** Add qi toward the next realm; returns true if a realm was broken through. */
    public boolean addProgress(double amount) {
        if (isAtTop()) {
            return false;
        }
        realmProgress += amount;
        int required = progressRequiredForNext();
        boolean advanced = false;
        while (realmProgress >= required && !isAtTop()) {
            realmProgress -= required;
            realmTier++;
            advanced = true;
            required = progressRequiredForNext();
        }
        if (advanced && realmTier == MAX_REALM_TIER) {
            realmProgress = Math.min(realmProgress, 1.0);
        }
        return advanced;
    }

    /** Sub-tier (tiểu cảnh) progress 0..1 within the current realm. */
    public double subTierProgress() {
        if (isAtTop()) {
            return 1.0;
        }
        return realmProgress / (double) progressRequiredForNext();
    }

    public TutienRealm.SubTier currentSubTier() {
        double p = subTierProgress();
        for (TutienRealm.SubTier st : TutienRealm.SubTier.values()) {
            if (p < st.progress()) {
                return st;
            }
        }
        return TutienRealm.SubTier.PERFECT;
    }

    /** Progress units needed to advance from the current tier to the next. */
    public int progressRequiredForNext() {
        if (isAtTop()) {
            return 0;
        }
        // Higher realms require exponentially more progress
        int tier = Math.max(1, realmTier);
        return Math.max(10, 20 * (int) Math.pow(1.28, tier - 1));
    }

    /** Total progress units accumulated into the current tier (raw value for display). */
    public double rawProgress() {
        return realmProgress;
    }

    /** Effective cultivation power: realm multiplier * sub-tier factor * body multiplier. */
    public double effectivePower() {
        return currentRealm().effectivePower(subTierProgress()) * bodyMultiplier();
    }

    /** Effective cultivation rate: base rate + body bonus. */
    public double effectiveCultivationRate() {
        return cultivationRate + bodyRateBonus();
    }

    // ---- Body constitution (thể chất) ----

    /** The current body type, or {@link BodyTypes#PHAM_NHAN} if unset/unknown. */
    public BodyType currentBody() {
        return BodyTypes.byId(bodyType).orElse(BodyTypes.PHAM_NHAN);
    }

    /** Whether the player can currently learn the given body type. */
    public boolean canLearnBody(String bodyId) {
        BodyType body = BodyTypes.byId(bodyId).orElse(null);
        if (body == null || body.id().equals(bodyType)) {
            return false;
        }
        return body.isUnlocked(realmTier, enlightenment);
    }

    /**
     * Learn a body constitution. Returns true if the player met the requirements and
     * the body was applied; false otherwise (unknown body, already has it, or requirements
     * not yet met).
     */
    public boolean learnBody(String bodyId) {
        BodyType body = BodyTypes.byId(bodyId).orElse(null);
        if (body == null || body.id().equals(bodyType)) {
            return false;
        }
        if (!body.isUnlocked(realmTier, enlightenment)) {
            return false;
        }
        this.bodyType = body.id();
        this.bodyProgress = 1.0;
        return true;
    }

    /** Progress (0..1) toward unlocking the given body type, or 0 if unknown. */
    public double bodyUnlockProgress(String bodyId) {
        BodyType body = BodyTypes.byId(bodyId).orElse(null);
        return body == null ? 0.0 : body.unlockProgress(realmTier, enlightenment);
    }

    /** Body power multiplier applied on top of the realm power. */
    private double bodyMultiplier() {
        return currentBody().effectivePowerMultiplier();
    }

    /** Body cultivation-rate bonus applied on top of the base rate. */
    private double bodyRateBonus() {
        return currentBody().cultivationRateBonus();
    }

    /** Body damage-reduction fraction (0..1). */
    public double bodyDefenseReduction() {
        return currentBody().defenseReduction();
    }

    // ---- Cultivation tick ----

    /**
     * Advance one cultivation tick. Returns the qi gained.
     * Qi accumulates into realm progress, weighted by cultivation rate and the player's
     * realm suppression of the world.
     */
    public double cultivate(double worldSuppression) {
        double gained = effectiveCultivationRate() * effectivePower() * (1.0 - worldSuppression * 0.5);
        qi += gained;
        if (addProgress(gained * 0.5)) {
            // Breakthrough handled by caller via events
        }
        return gained;
    }

    // ---- Getters / setters ----

    public int getRealmTier() {
        return realmTier;
    }

    public double getRealmProgress() {
        return realmProgress;
    }

    public double getQi() {
        return qi;
    }

    public double getCultivationRate() {
        return cultivationRate;
    }

    public double getEnlightenment() {
        return enlightenment;
    }

    public double getKarma() {
        return karma;
    }

    public int getAscensions() {
        return ascensions;
    }

    public String getBodyType() {
        return bodyType;
    }

    public double getBodyProgress() {
        return bodyProgress;
    }

    public void setRealmTier(int tier) {
        if (tier < 0 || tier > MAX_REALM_TIER) {
            throw new IllegalArgumentException("Invalid realm tier: " + tier);
        }
        this.realmTier = tier;
        this.realmProgress = Math.min(this.realmProgress, progressRequiredForNext() > 0 ? progressRequiredForNext() - 1 : 1.0);
    }

    public void setRealmProgress(double progress) {
        this.realmProgress = Math.max(0.0, progress);
    }

    public void setQi(double qi) {
        this.qi = qi;
    }

    public void setCultivationRate(double rate) {
        this.cultivationRate = Math.max(0.0, rate);
    }

    public void setEnlightenment(double enlightenment) {
        this.enlightenment = Math.max(0.0, Math.min(1.0, enlightenment));
    }

    public void addKarma(double amount) {
        this.karma += amount;
    }

    public void setBodyType(String bodyType) {
        this.bodyType = bodyType == null ? "" : bodyType;
    }

    public void addBodyProgress(double amount) {
        this.bodyProgress = Math.max(0.0, Math.min(1.0, this.bodyProgress + amount));
    }

    public void recordAscension() {
        this.ascensions++;
    }

    public void setAscensions(int ascensions) {
        this.ascensions = Math.max(0, ascensions);
    }

    /**
     * Record an ascension (phi thăng) if crossing into a new realm group
     * (Hạ / Trung / Thượng / Dị / Cấm / Tối cao). Returns true if an ascension was recorded.
     */
    public boolean recordAscensionIfNewGroup(int newTier) {
        TutienRealm newRealm = TutienRealm.byTier(newTier).orElse(TutienRealm.FIRST);
        TutienRealm current = TutienRealm.byTier(realmTier).orElse(TutienRealm.FIRST);
        if (newRealm.group() != current.group()) {
            this.ascensions++;
            return true;
        }
        return false;
    }

    // ---- Serialization (NBT) ----

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("realmTier", realmTier);
        tag.putDouble("realmProgress", realmProgress);
        tag.putDouble("qi", qi);
        tag.putDouble("cultivationRate", cultivationRate);
        tag.putDouble("enlightenment", enlightenment);
        tag.putDouble("karma", karma);
        tag.putInt("ascensions", ascensions);
        tag.putString("bodyType", bodyType);
        tag.putDouble("bodyProgress", bodyProgress);
        return tag;
    }

    public void fromTag(Tag tag) {
        if (!(tag instanceof CompoundTag compound)) {
            return;
        }
        this.realmTier = compound.getInt("realmTier");
        this.realmProgress = compound.getDouble("realmProgress");
        this.qi = compound.getDouble("qi");
        this.cultivationRate = compound.getDouble("cultivationRate");
        this.enlightenment = compound.getDouble("enlightenment");
        this.karma = compound.getDouble("karma");
        this.ascensions = compound.getInt("ascensions");
        this.bodyType = compound.getString("bodyType");
        this.bodyProgress = compound.getDouble("bodyProgress");
    }

    public CultivationState copy() {
        CultivationState copy = new CultivationState();
        copy.realmTier = realmTier;
        copy.realmProgress = realmProgress;
        copy.qi = qi;
        copy.cultivationRate = cultivationRate;
        copy.enlightenment = enlightenment;
        copy.karma = karma;
        copy.ascensions = ascensions;
        copy.bodyType = bodyType;
        copy.bodyProgress = bodyProgress;
        return copy;
    }

    /** Factory for a new mortal cultivator. */
    public static CultivationState create() {
        return new CultivationState();
    }
}
