package com.wajumod.item;

import com.wajumod.entity.PlushieEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PlushieAdjusterItem extends Item {
    private static final float[] SCALE_STEPS = {0.5f, 0.75f, 1.0f, 1.5f, 2.2f, 3.5f, 5.0f, 8.0f};
    private static final String[] SCALE_LABELS = {
            "迷你 (0.5x)",
            "小 (0.75x)",
            "標準 (1.0x)",
            "大 (1.5x)",
            "特大 (2.2x)",
            "巨大 (3.5x)",
            "超巨大 (5.0x)",
            "進擊的巨娃 (8.0x)"
    };

    public PlushieAdjusterItem(Properties properties) {
        super(properties);
    }

    public InteractionResult handlePlushieInteract(PlushieEntity plushie, Player player, InteractionHand hand) {
        if (!plushie.level().isClientSide) {
            if (player.isShiftKeyDown()) {
                float cur = plushie.getPlushieScale();
                int nextIdx = 0;
                for (int i = 0; i < SCALE_STEPS.length; i++) {
                    if (cur < SCALE_STEPS[i] - 0.05f) {
                        nextIdx = i;
                        break;
                    }
                    nextIdx = (i + 1) % SCALE_STEPS.length;
                }
                plushie.setPlushieScale(SCALE_STEPS[nextIdx]);
                plushie.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 0.9f + nextIdx * 0.1f);
                player.displayClientMessage(
                        Component.literal("玩偶尺寸已調整為：" + SCALE_LABELS[nextIdx])
                                .withStyle(ChatFormatting.AQUA), true);
            } else {
                boolean nextBillboard = !plushie.isBillboard();
                plushie.setBillboard(nextBillboard);
                if (!nextBillboard) {
                    plushie.setYRot(player.getYRot());
                }
                plushie.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.6f, nextBillboard ? 1.3f : 0.9f);
                player.displayClientMessage(
                        Component.literal(nextBillboard
                                ? "模式：始終面向玩家 (Billboard)"
                                : "模式：固定朝向（已鎖定當前角度）")
                                .withStyle(ChatFormatting.GOLD), true);
            }
        }
        return InteractionResult.sidedSuccess(plushie.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("娃聚擺拍專用小工具").withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.literal("右鍵玩偶：切換「始終面向玩家 / 固定朝向」").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("Shift+右鍵玩偶：切換大小（0.5x ~ 8.0x 巨娃！）").withStyle(ChatFormatting.GRAY));
    }
}
