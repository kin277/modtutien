package com.example.examplemod.commands;

import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealm;
import com.example.examplemod.core.TutienRealmManager;
import com.example.examplemod.events.TutienEvents;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * The {@code /tutien} command tree.
 *
 * <pre>
 * /tutien status [player]           - show a player's cultivation state
 * /tutien realms                    - list all 36 realms
 * /tutien realminfo &lt;tier&gt;         - show details of one realm
 * /tutien cultivate [player]        - cultivate (add qi/progress) for a player
 * /tutien breakthrough [player]     - request a breakthrough for a player
 * </pre>
 */
public final class TutienCommands {

    private TutienCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher, CommandBuildContext context) {
        dispatcher.register(Commands.literal("tutien")
                .requires(Commands.hasPermission(2))
                .then(Commands.literal("status")
                        .executes(ctx -> status(ctx, ctx.getSource().getPlayerOrException())))
                .then(Commands.argument("player", EntityArgument.player())
                        .executes(ctx -> status(ctx, EntityArgument.getPlayer(ctx, "player"))))
                .then(Commands.literal("realms")
                        .executes(TutienCommands::realms))
                .then(Commands.literal("realminfo")
                        .then(Commands.argument("tier", IntegerArgumentType.integer(1, 36))
                                .executes(TutienCommands::realmInfo)))
                .then(Commands.literal("cultivate")
                        .executes(ctx -> cultivate(ctx, ctx.getSource().getPlayerOrException(), 100.0))
                        .then(Commands.argument("amount", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(1.0))
                                .executes(ctx -> cultivate(ctx, ctx.getSource().getPlayerOrException(),
                                        com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "amount"))))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> cultivate(ctx, EntityArgument.getPlayer(ctx, "player"), 100.0))
                                .then(Commands.argument("amount", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg(1.0))
                                        .executes(ctx -> cultivate(ctx, EntityArgument.getPlayer(ctx, "player"),
                                                com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "amount"))))))
                .then(Commands.literal("breakthrough")
                        .executes(ctx -> breakthrough(ctx, ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> breakthrough(ctx, EntityArgument.getPlayer(ctx, "player"))))))
    }

    private static int status(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        TutienRealm realm = state.currentRealm();
        if (state.isMortal()) {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "[Tu Tiên] " + player.getDisplayName().getString() + ": Còn là phàm nhân (cảnh giới chưa xác định)."), true);
        } else {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "[Tu Tiên] " + player.getDisplayName().getString()
                            + " | Cảnh giới: " + realm.displayNameVN + " (" + state.getRealmTier() + "/36)"
                            + " | Tiểu cảnh: " + state.currentSubTier().name()
                            + " | Tiến độ: " + (int) state.rawProgress() + "/" + state.progressRequiredForNext()
                            + " | Khí lực: " + (int) state.getQi()
                            + " | Minh họa: " + (int) (state.getEnlightenment() * 100) + "%"
                            + " | Nghiệp lực: " + (int) state.getKarma()
                            + " | Phi thăng: " + state.getAscensions()), true);
        }
        return 1;
    }

    private static int realms(CommandContext<CommandSourceStack> ctx) {
        for (TutienRealm realm : TutienRealm.all()) {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "  " + String.format("%2d", realm.tier()) + ". " + realm.displayNameVN
                            + "  [" + realm.group().label() + "]  lực x" + realm.powerMultiplier()), false);
        }
        ctx.getSource().sendSuccess(() -> Component.literal("[Tu Tiên] Tổng cộng 36 cảnh giới."), true);
        return 1;
    }

    private static int realmInfo(CommandContext<CommandSourceStack> ctx) {
        int tier = IntegerArgumentType.getInteger(ctx, "tier");
        TutienRealm realm = TutienRealm.byTier(tier).orElse(null);
        if (realm == null) {
            ctx.getSource().sendFailure(Component.literal("[Tu Tiên] Không tìm thấy cảnh giới tier " + tier + "."));
            return 0;
        }
        ctx.getSource().sendSuccess(() -> Component.literal(
                "[Tu Tiên] Cảnh giới " + realm.displayNameVN
                        + " | Nhóm: " + realm.group().label()
                        + " | Lực số: x" + realm.powerMultiplier()
                        + " | Tàn áp: " + realm.suppression()
                        + " | Bậc tiếp theo: " + realm.next().map(TutienRealm::displayNameVN).orElse("(đỉnh)")), true);
        return 1;
    }

    private static int cultivate(CommandContext<CommandSourceStack> ctx, ServerPlayer player, double amount) {
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        double gained = state.cultivate(0.0);
        state.addProgress(amount);
        TutienEvents.onCultivationGain(player, state, gained + amount);
        TutienRealmManager.INSTANCE.persist(player.level(), player.getUUID());
        ctx.getSource().sendSuccess(() -> Component.literal(
                "[Tu Tiên] " + player.getDisplayName().getString() + " đã tu luyện thêm " + (int) amount + " tiến độ."), true);
        return 1;
    }

    private static int breakthrough(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        TutienEvents.tryBreakthrough(player, state);
        return 1;
    }
}
