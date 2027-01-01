package com.example.examplemod;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.RegistryObject;

/**
 * Cultivation items of the TuTien mod.
 *
 * <ul>
 *   <li>{@link #REALM_SEAL_ORB} - realm seal orb (linh châu): stores/transfers cultivation progress.</li>
 *   <li>{@link #BREAKTHROUGH_PILL} - breakthrough pill (đột cảnh đan): grants progress toward the next realm.</li>
 *   <li>{@link #ENLIGHTENMENT_STONE} - enlightenment stone (minh họa thạch): raises enlightenment.</li>
 *   <li>{@link #QI_PILL} - qi pill (khí đan): grants raw qi.</li>
 * </ul>
 */
public final class TutienItems {

    private TutienItems() {
    }

    public static final RegistryObject<Item> REALM_SEAL_ORB = Tutien.ITEMS.register("realm_seal_orb",
            () -> new Item(new Item.Properties()
                    .setId(Tutien.ITEMS.key("realm_seal_orb"))
                    .stacksTo(16)));

    public static final RegistryObject<Item> BREAKTHROUGH_PILL = Tutien.ITEMS.register("breakthrough_pill",
            () -> new Item(new Item.Properties()
                    .setId(Tutien.ITEMS.key("breakthrough_pill"))
                    .stacksTo(16)));

    public static final RegistryObject<Item> ENLIGHTENMENT_STONE = Tutien.ITEMS.register("enlightenment_stone",
            () -> new Item(new Item.Properties()
                    .setId(Tutien.ITEMS.key("enlightenment_stone"))
                    .stacksTo(16)));

    public static final RegistryObject<Item> QI_PILL = Tutien.ITEMS.register("qi_pill",
            () -> new Item(new Item.Properties()
                    .setId(Tutien.ITEMS.key("qi_pill"))
                    .stacksTo(16)));

    public static Item realmSealOrb() {
        return REALM_SEAL_ORB.get();
    }

    public static Item breakthroughPill() {
        return BREAKTHROUGH_PILL.get();
    }

    public static Item enlightenmentStone() {
        return ENLIGHTENMENT_STONE.get();
    }

    public static Item qiPill() {
        return QI_PILL.get();
    }

    /** Whether the given stack is one of the mod's cultivation items. */
    public static boolean isCultivationItem(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        Item item = stack.getItem();
        return item == realmSealOrb() || item == breakthroughPill()
                || item == enlightenmentStone() || item == qiPill();
    }

    /** The realm tier this cultivation item targets, or 0 for generic qi. */
    public static int targetTier(Item item) {
        if (item == breakthroughPill()) {
            return 1;
        }
        return 0;
    }
}
