package com.guzhenren.command;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.api.AptitudeGrade;
import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuPath;
import com.guzhenren.api.SubStage;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDatapackRegistries;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Map;

/**
 * Hệ thống lệnh /guzhenren dành cho kiểm thử, quản trị server và tra cứu Không Khiếu.
 */
@EventBusSubscriber(modid = GuZhenRenMod.MOD_ID)
public final class GuZhenRenCommands {
    private GuZhenRenCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("guzhenren")
                        .then(Commands.literal("status").executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            ApertureData ap = ModAttachments.getAperture(player);
                            if (!ap.isAwakened()) {
                                ctx.getSource().sendSuccess(() -> Component.translatable("message.guzhenren.not_awakened"), false);
                                return 1;
                            }
                            ctx.getSource().sendSuccess(() -> Component.translatable(
                                    "command.guzhenren.status_summary",
                                    Component.translatable(ap.getRank().getTranslationKey()),
                                    Component.translatable(ap.getSubStage().getTranslationKey()),
                                    Component.translatable(ap.getAptitudeGrade().getTranslationKey()),
                                    ap.getAptitudePercent(),
                                    String.format("%.1f/%.1f", ap.getCurrentEssence(), ap.getMaxEssence()),
                                    String.format("%.1f%%", ap.getWallProgress()),
                                    String.format("%.1f%%", ap.getApertureStress()),
                                    ap.getDemonicScore()
                            ), false);
                            for (Map.Entry<GuPath, Integer> entry : ap.getAllDaoMarks().entrySet()) {
                                if (entry.getValue() > 0) {
                                    ctx.getSource().sendSuccess(() -> Component.literal("  • ")
                                            .append(Component.translatable(entry.getKey().getTranslationKey()))
                                            .append(": " + entry.getValue() + " Đạo Ngân"), false);
                                }
                            }
                            return 1;
                        }))
                        .then(Commands.literal("awaken")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("grade", StringArgumentType.word()).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String gStr = StringArgumentType.getString(ctx, "grade");
                                    AptitudeGrade grade = AptitudeGrade.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE,
                                            net.minecraft.nbt.StringTag.valueOf(gStr)).result().orElse(AptitudeGrade.GRADE_A);
                                    ApertureData ap = ModAttachments.getAperture(player);
                                    ap.awakenWithGrade(grade, player.getRandom());
                                    ModNetworking.syncAperture(player);
                                    ctx.getSource().sendSuccess(() -> Component.translatable(
                                            "message.guzhenren.awaken_success",
                                            Component.translatable(ap.getAptitudeGrade().getTranslationKey()),
                                            ap.getAptitudePercent()
                                    ), true);
                                    return 1;
                                })))
                        .then(Commands.literal("rank")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("level", IntegerArgumentType.integer(1, 5))
                                        .then(Commands.argument("substage", IntegerArgumentType.integer(0, 3)).executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            ApertureData ap = ModAttachments.getAperture(player);
                                            if (!ap.isAwakened()) {
                                                ap.awakenWithGrade(AptitudeGrade.GRADE_A, player.getRandom());
                                            }
                                            ap.setRank(CultivationRank.fromLevel(IntegerArgumentType.getInteger(ctx, "level")));
                                            ap.setSubStage(SubStage.fromIndex(IntegerArgumentType.getInteger(ctx, "substage")));
                                            ap.setCurrentEssence(ap.getMaxEssence());
                                            ModNetworking.syncAperture(player);
                                            ctx.getSource().sendSuccess(() -> Component.translatable("message.guzhenren.breakthrough_success",
                                                    Component.translatable(ap.getRank().getTranslationKey()),
                                                    Component.translatable(ap.getSubStage().getTranslationKey())), true);
                                            return 1;
                                        }))))
                        .then(Commands.literal("essence")
                                .requires(src -> src.hasPermission(2))
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0)).executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ApertureData ap = ModAttachments.getAperture(player);
                                    ap.restoreEssence(FloatArgumentType.getFloat(ctx, "amount"));
                                    ModNetworking.syncAperture(player);
                                    return 1;
                                })))
                        .then(Commands.literal("unlockall")
                                .requires(src -> src.hasPermission(2))
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ApertureData ap = ModAttachments.getAperture(player);
                                    player.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY)
                                            .ifPresent(reg -> reg.forEach(r -> ap.unlockRecipe(r.id())));
                                    ModNetworking.syncAperture(player);
                                    ctx.getSource().sendSuccess(() -> Component.translatable("message.guzhenren.all_recipes_unlocked"), true);
                                    return 1;
                                }))
        );
    }
}
