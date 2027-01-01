package com.example.examplemod.client.ui;

import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealm;
import com.example.examplemod.core.TutienRealmManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * The realm lookup (tra cứu cảnh giới) screen, opened with the K keybind.
 *
 * <p>Lists all 36 realms of the multiverse grouped by the 6 groups
 * (Hạ / Trung / Thượng / Dị / Cấm / Tối cao), highlighting the player's current realm
 * and the next realm to break through into. Realm data is static, so the client can
 * render it without a server round-trip.
 */
public class TutienRealmLookupScreen extends Screen {

    private static final Component TITLE = Component.literal("Tra Cứu Cảnh Giới · Tu Tiên");
    private static final int LINE_HEIGHT = 18;

    private final List<String> lines = new ArrayList<>();
    private int scrollOffset = 0;
    private int contentHeight = 0;
    private boolean scrolling;
    private int scrollBarX;
    private int scrollBarY;
    private int scrollBarHeight;

    public TutienRealmLookupScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        rebuildLines();
    }

    private void rebuildLines() {
        lines.clear();
        var player = Minecraft.getInstance().player;
        CultivationState state = player != null
                ? TutienRealmManager.INSTANCE.getOptional(player.getUUID()).orElse(null) : null;
        int currentTier = state == null ? 0 : state.getRealmTier();

        for (TutienRealm realm : TutienRealm.all()) {
            String marker;
            if (currentTier == 0) {
                marker = "[?]";
            } else if (realm.tier() == currentTier) {
                marker = "[BAN]";
            } else if (realm.tier() == currentTier + 1) {
                marker = "[KE TIEP]";
            } else if (realm.tier() < currentTier) {
                marker = "[x]";
            } else {
                marker = "[?]";
            }
            lines.add(String.format("%s %2d. %-16s [%-10s] luc x%-7.1f",
                    marker, realm.tier(), realm.displayNameVN, realm.group().label(), realm.powerMultiplier()));
        }
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partial) {
        renderBackground(gg, mouseX, mouseY, partial);
        int titleY = 12;
        gg.drawCenteredString(this.font, TITLE, this.width / 2, titleY, 0xFFFFFF);
        gg.drawCenteredString(this.font,
                Component.literal("Nhan K de dong"),
                this.width / 2, titleY + 14, 0xAAAAAA);

        int listX = 10;
        int listY = titleY + 30;
        int listW = this.width - 20;
        int listH = this.height - listY - 16;

        gg.enableScissor(listX, listY, listX + listW, listY + listH);
        int y = listY - scrollOffset;
        for (String line : lines) {
            gg.drawString(this.font, line, listX + 6, y, 0xDDDDDD);
            y += LINE_HEIGHT;
        }
        gg.disableScissor();

        contentHeight = lines.size() * LINE_HEIGHT;
        if (contentHeight > listH) {
            scrollBarX = listX + listW - 6;
            scrollBarY = listY;
            scrollBarHeight = Math.max(20, (int) ((double) listH * listH / contentHeight));
            int maxScroll = Math.max(1, contentHeight - listH);
            int barY = scrollBarY + (int) ((double) (listH - scrollBarHeight)
                    * (scrollOffset / (double) maxScroll));
            gg.fill(scrollBarX, barY, scrollBarX + 4, barY + scrollBarHeight, 0x88888888);
            if (mouseX >= scrollBarX && mouseX <= scrollBarX + 4
                    && mouseY >= scrollBarY && mouseY <= scrollBarY + listH) {
                gg.fill(scrollBarX, mouseY - 8, scrollBarX + 4, mouseY + 8, 0xCCCCCCCC);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int listH = this.height - 60;
        if (contentHeight > 0
                && mouseX >= scrollBarX && mouseX <= scrollBarX + 4
                && mouseY >= scrollBarY && mouseY <= scrollBarY + listH) {
            scrolling = true;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        scrolling = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (scrolling) {
            int listH = this.height - 60;
            int maxScroll = Math.max(0, contentHeight - listH);
            if (maxScroll > 0) {
                double ratio = (mouseY - scrollBarY) / (double) listH;
                scrollOffset = (int) (ratio * maxScroll);
                scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollDelta) {
        int listH = this.height - 60;
        int maxScroll = Math.max(0, contentHeight - listH);
        if (maxScroll > 0) {
            scrollOffset = (int) (scrollOffset + scrollDelta * listH);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollDelta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        lines.clear();
    }
}
