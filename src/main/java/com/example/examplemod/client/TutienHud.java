package com.example.examplemod.client;

import com.example.examplemod.Tutien;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealm;
import com.example.examplemod.core.TutienRealmManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.AddGuiOverlayLayersEvent;
import net.minecraftforge.client.gui.overlay.ForgeLayer;
import net.minecraftforge.client.gui.overlay.ForgeLayeredDraw;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.List;

/**
 * Client-side HUD for the TuTien mod.
 *
 * <p>Two overlay layers are registered on the vanilla GUI layer stack:
 * <ul>
 *   <li>{@link CultivationHudLayer} on {@link ForgeLayeredDraw#HOTBAR_AND_DECOS} — the
 *       cultivation panel (top-left): realm name, sub-tier (tiểu cảnh), a progress bar
 *       with sub-tier threshold ticks, and derived stats (qi, effective power,
 *       enlightenment, ascensions).</li>
 *   <li>{@link FloatingMessageLayer} on {@link ForgeLayeredDraw#CONTEXTUAL_INFO} — transient
 *       messages (tribulation warnings, breakthrough results) stacked at the top-center,
 *       color-coded by type with fade in/out. While a tribulation warning is active a
 *       pulsing red banner is shown.</li>
 * </ul>
 *
 * <p>{@link AddGuiOverlayLayersEvent} is delivered on its own dedicated event bus
 * (not the mod or forge bus), so {@link #registerOverlays()} must be invoked during
 * client setup; {@code ClientTickEvent} is delivered on the forge bus.
 */
public final class TutienHud {

    /** How long a floating message stays on screen (ticks). */
    private static final int MESSAGE_LIFE = 80;
    /** Fade-in / fade-out window (ticks) at the start and end of a message's life. */
    private static final int FADE_TICKS = 10;

    /** Transient floating messages, rendered at the top-center. */
    private static final List<FloatingMessage> FLOATING = new ArrayList<>();

    /** Message type determines the render color. */
    public enum MessageType {
        /** Heavenly tribulation (thiên kiếp) warning — red. */
        TRIBULATION(0xFF5A5A),
        /** Successful breakthrough / ascension — gold. */
        SUCCESS(0xFFD27A),
        /** Informational — white. */
        INFO(0xFFFFFF);

        private final int color;

        MessageType(int color) {
            this.color = color;
        }

        public int color() {
            return color;
        }
    }

    private record FloatingMessage(Component text, MessageType type, int life) {
        FloatingMessage withLife() {
            return new FloatingMessage(text, type, life - 1);
        }
    }

    private TutienHud() {
    }

    /** Register the HUD overlay layers. Call once from client setup. */
    public static void registerOverlays() {
        AddGuiOverlayLayersEvent.BUS.addListener(TutienHud::onAddGuiOverlayLayers);
    }

    private static void onAddGuiOverlayLayers(AddGuiOverlayLayersEvent event) {
        ForgeLayeredDraw draw = event.getLayeredDraw();
        draw.add(ForgeLayeredDraw.HOTBAR_AND_DECOS,
                ResourceLocation.tryBuild(Tutien.MODID, "cultivation_hud"), new CultivationHudLayer());
        draw.add(ForgeLayeredDraw.CONTEXTUAL_INFO,
                ResourceLocation.tryBuild(Tutien.MODID, "floating_messages"), new FloatingMessageLayer());
    }

    // ---- Message helpers (called from the client-only packet receiver) ----

    /** Add a tribulation warning message near an entity (client-only). */
    public static void addTribulationMessage(Component text, Entity entity) {
        addMessage(text, MessageType.TRIBULATION);
    }

    /** Add a generic floating message (client-only). */
    public static void addMessage(Component text, MessageType type) {
        if (text == null) {
            return;
        }
        FLOATING.add(new FloatingMessage(text, type, MESSAGE_LIFE));
        // Cap the list so a flood of packets can't grow it unbounded.
        if (FLOATING.size() > 12) {
            FLOATING.remove(0);
        }
    }

    // ---- Cultivation panel ----

    /** The cultivation HUD layer rendered above the hotbar (top-left panel). */
    private static final class CultivationHudLayer implements ForgeLayer {
        @Override
        public void render(GuiGraphics gg, net.minecraft.client.DeltaTracker dt) {
            var player = Minecraft.getInstance().player;
            if (player == null) {
                return;
            }
            CultivationState state = TutienRealmManager.INSTANCE.getOptional(player.getUUID()).orElse(null);
            if (state == null) {
                return;
            }

            // Mortal players still get a minimal panel so the HUD isn't empty.
            boolean mortal = state.isMortal();
            TutienRealm realm = state.currentRealm();

            // Panel geometry
            int panelX = 8;
            int panelY = 8;
            int panelW = 224;
            int panelH = mortal ? 30 : 90;

            // Background
            gg.fill(panelX, panelY, panelX + panelW, panelY + panelH, 0x66000000);
            gg.hLine(panelX, panelX + panelW, panelY, 0xFFFFFFFF);
            gg.hLine(panelX, panelX + panelW, panelY + panelH - 1, 0xFFFFFFFF);
            gg.vLine(panelX, panelY, panelY + panelH, 0xFFFFFFFF);
            gg.vLine(panelX + panelW - 1, panelY, panelY + panelH, 0xFFFFFFFF);

            if (mortal) {
                gg.drawString(Minecraft.getInstance().font,
                        "[Tu Tiên] Phàm nhân · tu vi chưa xác định",
                        panelX + 8, panelY + 10, 0xBBBBBB, false);
                return;
            }

            // Row 1: realm name + tier
            gg.drawString(Minecraft.getInstance().font,
                    realm.displayNameVN + " (" + state.getRealmTier() + "/36)",
                    panelX + 8, panelY + 6, 0xFFFFFF, false);

            // Row 2: sub-tier + ascensions
            gg.drawString(Minecraft.getInstance().font,
                    "Tiểu cảnh: " + state.currentSubTier().name()
                            + "  ·  Phi thăng: " + state.getAscensions(),
                    panelX + 8, panelY + 22, 0xCCCCCC, false);

            // Row 2b: body constitution + its bonuses
            var body = state.currentBody();
            if (!body.id().equals(com.example.examplemod.core.BodyTypes.PHAM_NHAN.id())) {
                gg.drawString(Minecraft.getInstance().font,
                        "Thể chất: " + body.displayNameVN()
                                + "  ·  Lực x" + String.format("%.2f", body.effectivePowerMultiplier())
                                + "  ·  Phòng +" + (int) (body.defenseReduction() * 100) + "%",
                        panelX + 8, panelY + 34, 0xFFD27A, false);
            }

            // Progress bar with sub-tier threshold ticks (Nhập 25% / Hóa 50% / Đỉnh 75%)
            int barX = panelX + 8;
            int barY = panelY + 46;
            int barW = panelW - 16;
            int barH = 10;
            double progress = state.isAtTop() ? 1.0
                    : Math.min(1.0, state.rawProgress() / Math.max(1, state.progressRequiredForNext()));
            gg.fill(barX, barY, barX + barW, barY + barH, 0x40000000);
            gg.fill(barX, barY, barX + (int) (barW * progress), barY + barH, 0xFF33CC66);
            // threshold ticks
            for (TutienRealm.SubTier st : TutienRealm.SubTier.values()) {
                if (st == TutienRealm.SubTier.PERFECT) {
                    continue; // 100% is the end of the bar, no tick needed
                }
                int tickX = barX + (int) (barW * st.progress());
                gg.vLine(tickX, barY, barY + barH, 0x88FFFFFF);
            }
            gg.hLine(barX, barX + barW, barY, 0xFFFFFFFF);
            gg.hLine(barX, barX + barW, barY + barH - 1, 0xFFFFFFFF);

            // Row 3: progress numbers
            String progressText = "Tiến độ: " + (int) state.rawProgress()
                    + "/" + state.progressRequiredForNext()
                    + (state.isAtTop() ? " (đỉnh)" : "");
            gg.drawString(Minecraft.getInstance().font, progressText,
                    panelX + 8, panelY + 62, 0xDDDDDD, false);

            // Row 4: derived stats
            gg.drawString(Minecraft.getInstance().font,
                    "Khí lực " + (int) state.getQi()
                            + "  ·  Lực " + String.format("%.1f", state.effectivePower())
                            + "  ·  Minh họa " + (int) (state.getEnlightenment() * 100) + "%",
                    panelX + 8, panelY + 74, 0xAAAAAA, false);
        }
    }

    // ---- Floating messages + tick ----

    /** Age floating messages (called from client tick). */
    @Mod.EventBusSubscriber(modid = Tutien.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class HudTick {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent.Post event) {
            if (FLOATING.isEmpty()) {
                return;
            }
            FLOATING.replaceAll(FloatingMessage::withLife);
            FLOATING.removeIf(msg -> msg.life() <= 0);
        }
    }

    /** Layer that renders floating messages (top-center) and the tribulation banner. */
    static final class FloatingMessageLayer implements ForgeLayer {
        @Override
        public void render(GuiGraphics gg, net.minecraft.client.DeltaTracker dt) {
            if (FLOATING.isEmpty()) {
                return;
            }
            var mc = Minecraft.getInstance();
            int font = mc.font;

            // Banner: pulsing red "thiên kiếp" warning while a tribulation message is active.
            boolean tribulationActive = FLOATING.stream().anyMatch(m -> m.type() == MessageType.TRIBULATION);
            if (tribulationActive) {
                // pulse based on tick for a subtle blink
                int pulse = (mc.player != null && (mc.player.tickCount % 20 < 10)) ? 0xFFFF4444 : 0xFF882222;
                String banner = "⚠ Thiên kiếp đang giáng xuống!";
                gg.drawCenteredString(font, banner,
                        gg.guiWidth() / 2, 12, pulse);
            }

            // Stack messages below the banner, fading in/out.
            int y = 34;
            for (FloatingMessage msg : FLOATING) {
                int alpha = fadeAlpha(msg.life());
                int color = msg.type().color() | (alpha << 24);
                String text = msg.text().getString();
                gg.drawString(font, text,
                        gg.guiWidth() / 2 - font.width(text) / 2, y, color, true);
                y -= 16;
            }
        }

        /** Compute 0..255 alpha from the remaining life, fading in/out at the edges. */
        private static int fadeAlpha(int life) {
            int fadeIn = Math.min(MESSAGE_LIFE - life, FADE_TICKS);
            int fadeOut = Math.min(life, FADE_TICKS);
            int min = Math.min(fadeIn, fadeOut);
            return (int) (255.0 * (min / (double) FADE_TICKS));
        }
    }
}
