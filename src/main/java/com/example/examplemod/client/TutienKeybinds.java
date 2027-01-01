package com.example.examplemod.client;

import com.example.examplemod.Tutien;
import com.example.examplemod.common.network.BreakthroughRequestPacket;
import com.example.examplemod.common.network.CultivateRequestPacket;
import com.example.examplemod.common.network.TutienNetwork;
import com.example.examplemod.client.ui.TutienRealmLookupScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side keybinds and input handling.
 *
 * <ul>
 *   <li>{@link #CULTIVATE} (R) - cultivate (request server cultivation).</li>
 *   <li>{@link #BREAKTHROUGH} (B) - request a realm breakthrough.</li>
 *   <li>{@link #REALM_LOOKUP} (K) - open the realm lookup (tra cứu cảnh giới) screen.</li>
 * </ul>
 *
 * <p>{@code RegisterKeyMappingsEvent} is delivered on the <em>mod</em> event bus, while
 * {@code ClientTickEvent} is delivered on the <em>forge</em> event bus, so they are handled by
 * two separate subscribers.
 */
public final class TutienKeybinds {

    public static final KeyMapping.Category CATEGORY =
            new KeyMapping.Category(ResourceLocation.fromNamespaceAndPath(Tutien.MODID, "main"));

    public static final KeyMapping CULTIVATE = new KeyMapping(
            "tutien.cultivate", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);

    public static final KeyMapping BREAKTHROUGH = new KeyMapping(
            "tutien.breakthrough", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, CATEGORY);

    public static final KeyMapping REALM_LOOKUP = new KeyMapping(
            "tutien.realm_lookup", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, CATEGORY);

    private TutienKeybinds() {
    }

    /** Mod bus subscriber: registers the keybinds with the client options. */
    @Mod.EventBusSubscriber(modid = Tutien.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class KeybindRegistration {
        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
            event.registerCategory(CATEGORY);
            event.register(CULTIVATE);
            event.register(BREAKTHROUGH);
            event.register(REALM_LOOKUP);
        }
    }

    /** Forge bus subscriber: consumes clicks each tick and dispatches the requests. */
    @Mod.EventBusSubscriber(modid = Tutien.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class KeybindInput {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
            var player = Minecraft.getInstance().player;
            if (player == null) {
                return;
            }
            // consumeClick returns true only for fresh presses, avoiding repeats/spam.
            while (CULTIVATE.consumeClick()) {
                TutienNetwork.CHANNEL.send(new CultivateRequestPacket(50.0),
                        net.minecraftforge.network.PacketDistributor.SERVER.noArg());
            }
            while (BREAKTHROUGH.consumeClick()) {
                TutienNetwork.CHANNEL.send(new BreakthroughRequestPacket(),
                        net.minecraftforge.network.PacketDistributor.SERVER.noArg());
            }
            while (REALM_LOOKUP.consumeClick()) {
                Minecraft.getInstance().setScreen(new TutienRealmLookupScreen());
            }
        }
    }
}
