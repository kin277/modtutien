package com.example.examplemod.common;

import com.example.examplemod.Tutien;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * Registers the mod's custom entity attributes.
 *
 * <ul>
 *   <li>{@link #QI_POWER} - total spiritual power (vực lực) derived from the cultivation state,
 *       exposed on players so other systems (damage, VFX) can read it through the vanilla
 *       attribute system.</li>
 *   <li>{@link #CULTIVATION_SPEED} - cultivation gain rate multiplier (truyền linh / truyền thừa).</li>
 *   <li>{@link #REALM_SUPPRESSION} - how strongly this entity suppresses lower-realm entities.</li>
 * </ul>
 *
 * <p>Attributes are doubles only in 1.21.10; realm identity (string) is kept in
 * {@link com.example.examplemod.core.CultivationState} and synced via packets.
 */
@Mod.EventBusSubscriber(modid = Tutien.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class TutienRegistrar {

    private TutienRegistrar() {
    }

    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, Tutien.MODID);

    public static final RegistryObject<Attribute> QI_POWER =
            ATTRIBUTES.register("qi_power", () -> new RangedAttribute(
                    "tutien.qi_power", 1.0D, 0.0D, 10000.0D).setSyncable(true));

    public static final RegistryObject<Attribute> CULTIVATION_SPEED =
            ATTRIBUTES.register("cultivation_speed", () -> new RangedAttribute(
                    "tutien.cultivation_speed", 1.0D, 0.0D, 100.0D).setSyncable(true));

    public static final RegistryObject<Attribute> REALM_SUPPRESSION =
            ATTRIBUTES.register("realm_suppression", () -> new RangedAttribute(
                    "tutien.realm_suppression", 0.0D, 0.0D, 100.0D).setSyncable(true));

    /**
     * Register the attribute DeferredRegister on the mod bus group.
     *
     * <p>Must be called during mod construction: {@link EntityAttributeModificationEvent}
     * (which adds the attributes to entity types) fires after registration and before
     * the common setup event, so registering later would silently drop them.
     */
    public static void register(BusGroup modBusGroup) {
        ATTRIBUTES.register(modBusGroup);
    }

    @SubscribeEvent
    public static void onEntityAttributeModification(EntityAttributeModificationEvent event) {
        // Resolve Holder<Attribute> from the registry (add/has require Holder, not Attribute)
        var qiHolder = ForgeRegistries.ATTRIBUTES.getHolder(QI_POWER.getId()).orElse(null);
        var speedHolder = ForgeRegistries.ATTRIBUTES.getHolder(CULTIVATION_SPEED.getId()).orElse(null);
        var suppressionHolder = ForgeRegistries.ATTRIBUTES.getHolder(REALM_SUPPRESSION.getId()).orElse(null);
        if (qiHolder == null || speedHolder == null || suppressionHolder == null) {
            return;
        }
        event.getTypes().forEach(entityType -> {
            // Only players get cultivation attributes (they are the only cultivators for now)
            if (entityType != net.minecraft.world.entity.EntityType.PLAYER) {
                return;
            }
            if (!event.has(entityType, qiHolder)) {
                event.add(entityType, qiHolder);
            }
            if (!event.has(entityType, speedHolder)) {
                event.add(entityType, speedHolder);
            }
            if (!event.has(entityType, suppressionHolder)) {
                event.add(entityType, suppressionHolder);
            }
        });
    }
}
