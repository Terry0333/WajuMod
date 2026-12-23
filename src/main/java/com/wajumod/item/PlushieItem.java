package com.wajumod.item;

import com.wajumod.entity.PlushieEntity;
import com.wajumod.plushie.PlushieCatalog;
import com.wajumod.plushie.ShoulderPlushieData;
import com.wajumod.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class PlushieItem extends Item {
    private final PlushieCatalog.PlushieInfo info;

    public PlushieItem(PlushieCatalog.PlushieInfo info, Properties properties) {
        super(properties);
        this.info = info;
    }

    public PlushieCatalog.PlushieInfo getInfo() {
        return info;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        Player player = context.getPlayer();
        Vec3 hit = context.getClickLocation();
        Direction face = context.getClickedFace();

        double x = hit.x;
        double y = hit.y;
        double z = hit.z;

        // If placed on a vertical wall or underside, nudge slightly outward so it doesn't clip into the block
        if (face.getAxis().isHorizontal()) {
            x += face.getStepX() * 0.22;
            z += face.getStepZ() * 0.22;
        } else if (face == Direction.DOWN) {
            y -= 0.58 * info.defaultScale();
        }

        if (!level.isClientSide) {
            PlushieEntity plushie = ModEntities.PLUSHIE.get().create(level);
            if (plushie != null) {
                plushie.setPos(x, y, z);
                plushie.setPlushieId(info.id());
                plushie.setPlushieScale(info.defaultScale());
                plushie.setBillboard(true);
                if (player != null) {
                    plushie.setYRot(player.getYRot());
                }
                level.addFreshEntity(plushie);
                level.playSound(null, x, y, z, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.85f, 1.15f);

                if (player != null && !player.getAbilities().instabuild) {
                    context.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()) {
            if (!level.isClientSide) {
                ShoulderPlushieData.MountResult res = ShoulderPlushieData.tryMount(player, info.id());
                if (res == ShoulderPlushieData.MountResult.MOUNTED_LEFT
                        || res == ShoulderPlushieData.MountResult.MOUNTED_RIGHT) {
                    String side = (res == ShoulderPlushieData.MountResult.MOUNTED_LEFT) ? "左肩" : "右肩";
                    if (!player.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.WOOL_PLACE,
                            SoundSource.PLAYERS, 0.85f, 1.35f);
                    player.displayClientMessage(
                            Component.literal("✨ 已將「" + info.band() + " " + info.nameZh() + "」放到" + side + "上！（按 G 鍵或空手 Shift+右鍵地面可取下）")
                                    .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                } else {
                    level.playSound(null, player.blockPosition(), SoundEvents.WOOL_STEP,
                            SoundSource.PLAYERS, 0.7f, 0.75f);
                    player.displayClientMessage(
                            Component.literal("肩膀已經坐滿了！（按 G 鍵或空手 Shift+右鍵地面可取下）")
                                    .withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("所屬樂團：")
                .withStyle(ChatFormatting.GRAY)
                .append(Component.literal(info.band())
                        .withStyle(Style.EMPTY.withColor(info.bandColor()))));
        tooltip.add(Component.literal("版本：" + info.versionZh())
                .withStyle(ChatFormatting.DARK_GRAY));
        tooltip.add(Component.literal("右鍵擺放於地面、地墊或捷運座椅")
                .withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("對空 Shift+右鍵放上肩膀帶著走（最多 2 隻，按 G 取下）")
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("輕點可摸頭，空手 Shift+右鍵地上娃上肩，左鍵收回")
                .withStyle(ChatFormatting.GRAY));
    }
}
