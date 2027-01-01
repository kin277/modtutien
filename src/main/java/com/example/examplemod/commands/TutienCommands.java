package com.example.examplemod.commands;

import com.example.examplemod.core.BodyTypes;
import com.example.examplemod.core.CultivationState;
import com.example.examplemod.core.TutienRealm;
import com.example.examplemod.core.TutienRealmManager;
import com.example.examplemod.common.network.TutienNetwork;
import com.example.examplemod.events.TutienEvents;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
                                .executes(ctx -> breakthrough(ctx, EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("body")
                        .executes(TutienCommands::body)
                        .then(Commands.argument("body", StringArgumentType.string())
                                .executes(ctx -> bodyLearn(ctx, ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "body"))))));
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

    /** /tutien body - show the player's current body and the bodies they can learn. */
    private static int body(CommandContext<CommandSourceStack> ctx) {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        var current = state.currentBody();
        ctx.getSource().sendSuccess(() -> Component.literal(
                "[Tu Tiên] " + player.getDisplayName().getString()
                        + " | Thể chất: " + current.displayNameVN()
                        + " | Lực x" + String.format("%.2f", current.effectivePowerMultiplier())
                        + " | Tu luyện +" + current.cultivationRateBonus()
                        + " | Phòng +" + (int) (current.defenseReduction() * 100) + "%"), true);

        var unlockable = BodyTypes.unlockable(state.getRealmTier(), state.getEnlightenment(), current.id());
        if (unlockable.isEmpty()) {
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "[Tu Tiên] Chưa mở khóa được thể chất nào khác."), false);
        } else {
            for (var body : unlockable) {
                ctx.getSource().sendSuccess(() -> Component.literal(
                        "  - " + body.displayNameVN() + " (tier ≥" + body.minRealmTier()
                                + ", minh họa ≥" + (int) (body.minEnlightenment() * 100) + "%)"
                                + ": /tutien body " + body.id()), false);
            }
        }
        return 1;
    }

    /** /tutien body <id> - learn a body constitution the player has unlocked. */
    private static int bodyLearn(CommandContext<CommandSourceStack> ctx, ServerPlayer player, String bodyId) {
        CultivationState state = TutienRealmManager.INSTANCE.get(player.getUUID());
        var body = BodyTypes.byId(bodyId).orElse(null);
        if (body == null) {
            ctx.getSource().sendFailure(Component.literal(
                    "[Tu Tiên] Không tìm thấy thể chất: " + bodyId + ". Gọi /tutien body để xem danh sách."));
            return 0;
        }
        if (body.id().equals(state.currentBody().id())) {
            ctx.getSource().sendFailure(Component.literal(
                    "[Tu Tiên] Đã có thể chất " + body.displayNameVN() + "."));
            return 0;
        }
        if (!state.canLearnBody(bodyId)) {
            ctx.getSource().sendFailure(Component.literal(
                    "[Tu Tiên] Chưa đủ điều kiện học " + body.displayNameVN()
                            + " (cần tier ≥" + body.minRealmTier()
                            + ", minh họa ≥" + (int) (body.minEnlightenment() * 100) + "%)."));
            return 0;
        }
        if (state.learnBody(bodyId)) {
            TutienRealmManager.INSTANCE.persist(player.level(), player.getUUID());
            TutienNetwork.syncTo(player);
            // Purple-gold glow VFX for learning the new body constitution
            TutienNetwork.broadcastVfx(player, com.example.examplemod.core.TutienVfx.BODY_GLOW);
            ctx.getSource().sendSuccess(() -> Component.literal(
                    "[Tu Tiên] " + player.getDisplayName().getString()
                            + " đã thuần hóa thể chất " + body.displayNameVN() + "!"), true);
            return 1;
        }
        ctx.getSource().sendFailure(Component.literal("[Tu Tiên] Học thể chất thất bại."));
        return 0;
    }
}
