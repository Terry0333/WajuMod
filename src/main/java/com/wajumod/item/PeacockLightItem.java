package com.wajumod.item;

import com.wajumod.block.PeacockAuraLightBlock;
import com.wajumod.block.PeacockLightMode;
import com.wajumod.block.entity.PeacockLightBlockEntity;
import com.wajumod.client.PeacockGlareOverlay;
import com.wajumod.registry.ModBlocks;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

import java.util.List;

/**
 * Handheld + Placeable Overclocked 厄介孔雀燈!
 * - Right-click in air: Blinding wave burst (particles + dynamic room flash + eye-blinding screen glare!)
 * - Shift + Right-click in air: Cycles mode (高頻爆閃 / 厄介彩虹亂閃 / 應援純色爆亮) & band colors!
 * - Placing on ground preserves the handheld mode & color automatically!
 */
public class PeacockLightItem extends BlockItem {
    private static final String TAG_MODE = "PeacockMode";
    private static final String TAG_COLOR = "PeacockColor";

    public PeacockLightItem(Block block, Properties properties) {
        super(block, properties);
    }

    public static int getMode(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return (tag != null && tag.contains(TAG_MODE))
                ? PeacockLightMode.clampMode(tag.getInt(TAG_MODE))
                : PeacockLightMode.MODE_STROBE;
    }

    public static int getColorIndex(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return (tag != null && tag.contains(TAG_COLOR))
                ? PeacockLightMode.clampColor(tag.getInt(TAG_COLOR))
                : 0;
    }

    public static void setModeAndColor(ItemStack stack, int mode, int color) {
        CompoundTag tag = stack.getOrCreateTag();
        tag.putInt(TAG_MODE, PeacockLightMode.clampMode(mode));
        tag.putInt(TAG_COLOR, PeacockLightMode.clampColor(color));
    }

    @Override
    protected boolean updateCustomBlockEntityTag(BlockPos pos, Level level, @Nullable Player player,
                                                 ItemStack stack, BlockState state) {
        boolean res = super.updateCustomBlockEntityTag(pos, level, player, stack, state);
        if (!level.isClientSide) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be instanceof PeacockLightBlockEntity peacockBe) {
                peacockBe.setModeAndColor(getMode(stack), getColorIndex(stack));
            }
        }
        return res;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        int mode = getMode(stack);
        int colorIdx = getColorIndex(stack);

        if (player.isShiftKeyDown()) {
            // Shift + Right-click in air: cycle handheld mode (and if already in Band Overdrive, cycle band colors!)
            if (!level.isClientSide) {
                if (mode == PeacockLightMode.MODE_BAND_OVERDRIVE) {
                    int nextColor = (colorIdx + 1) % PeacockLightMode.BAND_COLORS.length;
                    if (nextColor == 0) {
                        // Wrapped all band colors -> back to Strobe!
                        setModeAndColor(stack, PeacockLightMode.MODE_STROBE, 0);
                        player.displayClientMessage(
                                Component.literal("⚡ 手持孔雀燈模式：" + PeacockLightMode.getModeNameZh(PeacockLightMode.MODE_STROBE))
                                        .withStyle(ChatFormatting.GOLD), true);
                    } else {
                        setModeAndColor(stack, PeacockLightMode.MODE_BAND_OVERDRIVE, nextColor);
                        PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(nextColor);
                        player.displayClientMessage(
                                Component.literal("✦ 手持應援純色爆亮：" + bc.nameZh())
                                        .withStyle(bc.chatColor()), true);
                    }
                } else {
                    int nextMode = (mode + 1) % PeacockLightMode.MODE_COUNT;
                    setModeAndColor(stack, nextMode, colorIdx);
                    player.displayClientMessage(
                            Component.literal("⚡ 手持孔雀燈模式：" + PeacockLightMode.getModeNameZh(nextMode))
                                    .withStyle(PeacockLightMode.getModeChatColor(nextMode)), true);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.5f);
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }

        // Normal Right-click in air: VIOLENTLY WAVE THE PEACOCK LIGHT!
        if (level.isClientSide) {
            int finalMode = mode;
            int finalColor = colorIdx;
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                    PeacockGlareOverlay.triggerHandWave(finalMode, finalColor));
        } else if (level instanceof ServerLevel serverLevel) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            Vec3 pos = eye.add(look.scale(1.25));

            // 1. Brief wide-area real dynamic flash light around the waving player!
            Block auraBlock = ModBlocks.PEACOCK_AURA_LIGHT.get();
            BlockPos[] flashSpots = {
                    BlockPos.containing(pos),
                    player.blockPosition().above(2),
                    BlockPos.containing(eye.add(look.scale(2.8)))
            };
            for (BlockPos fp : flashSpots) {
                if (serverLevel.isLoaded(fp)) {
                    BlockState existing = serverLevel.getBlockState(fp);
                    if (existing.isAir() || existing.is(auraBlock)) {
                        serverLevel.setBlock(fp, auraBlock.defaultBlockState().setValue(PeacockAuraLightBlock.LEVEL, 15), 3);
                        serverLevel.scheduleTick(fp, auraBlock, 6);
                    }
                }
            }

            // 2. Massive blinding wave burst particles in active mode/color!
            serverLevel.sendParticles(ParticleTypes.FLASH, pos.x, pos.y, pos.z, 5, 0.35, 0.35, 0.35, 0.0);
            serverLevel.sendParticles(new DustParticleOptions(new Vector3f(1.0f, 1.0f, 1.0f), 2.8f),
                    pos.x, pos.y, pos.z, 24, 0.65, 0.55, 0.65, 0.02);

            if (mode == PeacockLightMode.MODE_RAINBOW_CHAOS) {
                for (int rgb : new int[]{0xFF1493, 0x00FFFF, 0xFFEE00, 0xBF00FF}) {
                    Vector3f c = new Vector3f(((rgb >> 16) & 0xFF) / 255f, ((rgb >> 8) & 0xFF) / 255f, (rgb & 0xFF) / 255f);
                    serverLevel.sendParticles(new DustParticleOptions(c, 2.5f),
                            pos.x, pos.y, pos.z, 10, 0.70, 0.55, 0.70, 0.03);
                }
            } else {
                PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(colorIdx);
                serverLevel.sendParticles(new DustParticleOptions(new Vector3f(bc.r(), bc.g(), bc.b()), 2.6f),
                        pos.x, pos.y, pos.z, 32, 0.68, 0.55, 0.68, 0.03);
            }

            serverLevel.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 18, 0.55, 0.45, 0.55, 0.10);
            level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.85f, 1.9f);
        }

        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        int mode = getMode(stack);
        PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(getColorIndex(stack));
        tooltip.add(Component.literal("⚡ 超極致過曝厄介孔雀燈（直視致盲警告！）").withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.literal("目前模式：" + PeacockLightMode.getModeNameZh(mode)).withStyle(PeacockLightMode.getModeChatColor(mode)));
        tooltip.add(Component.literal("應援色：" + bc.nameZh()).withStyle(bc.chatColor()));
        tooltip.add(Component.literal("【放置後】右鍵切模式／關閉，Shift+右鍵切換 11 種應援色").withStyle(ChatFormatting.YELLOW));
        tooltip.add(Component.literal("【手持時】右鍵揮舞爆閃，Shift+右鍵切換模式／色").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.literal("🛡️ 預設按 K 鍵可即時開關「護眼模式（降低閃爍）」").withStyle(ChatFormatting.GREEN));
    }
}
