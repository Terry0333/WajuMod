package com.wajumod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wajumod.block.HorizontalDecorBlock;
import com.wajumod.block.PeacockLightBlock;
import com.wajumod.block.entity.PeacockLightBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Renders the Ultra-Orange (UO / 究極橘) high-frequency blinding strobe peacock light
 * inspired by 1602524944-1-192.mp4:
 * - 11-rod 180-degree semicircular incandescent white-yellow-orange fan
 * - High-frequency violent contrast strobe (crisp orange rods <-> nuclear overexposed orange bloom)
 * - Huge additive orange-amber glare wash flooding the surrounding area on every peak flash
 */
public class PeacockLightRenderer implements BlockEntityRenderer<PeacockLightBlockEntity> {

    private static final int ROD_COUNT = 11;
    private static final float FAN_MIN_DEG = -80.0f;
    private static final float FAN_MAX_DEG = 80.0f;

    public PeacockLightRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PeacockLightBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(PeacockLightBlock.LIT) || !state.getValue(PeacockLightBlock.LIT)) {
            return;
        }

        // High-frequency UO strobe envelope (~18 Hz hard strobe with violent peak bursts!)
        long ms = System.nanoTime() / 1_000_000L;
        int phase = (int) ((ms / 28L) % 6L);
        // Sharp high-contrast strobe pattern:
        // 0: NUCLEAR PEAK! | 1: Bright Peak | 2: Sharp dim dip (clear orange rods)
        // 3: NUCLEAR PEAK! | 4: Sharp dim dip | 5: Medium-bright surge
        float intensity;
        boolean nuclearPeak;
        switch (phase) {
            case 0, 3 -> {
                intensity = 1.0f;
                nuclearPeak = true;
            }
            case 1 -> {
                intensity = 0.85f;
                nuclearPeak = true;
            }
            case 5 -> {
                intensity = 0.65f;
                nuclearPeak = false;
            }
            default -> {
                // Sharp brief dip so your eyes see the crisp 11 orange fan rods -> makes the next flash feel blinding!
                intensity = 0.22f;
                nuclearPeak = false;
            }
        }

        Direction facing = state.hasProperty(HorizontalDecorBlock.FACING)
                ? state.getValue(HorizontalDecorBlock.FACING)
                : Direction.NORTH;

        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());

        // 1. 11-Rod 180° Semicircular Blazing UO Peacock Fan!
        poseStack.pushPose();
        poseStack.translate(0.5, 0.30, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        for (int i = 0; i < ROD_COUNT; i++) {
            float frac = i / (float) (ROD_COUNT - 1);
            float deg = FAN_MIN_DEG + frac * (FAN_MAX_DEG - FAN_MIN_DEG);

            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(deg));
            Matrix4f mat = poseStack.last().pose();

            float rodLen = nuclearPeak ? 0.92f : 0.72f;
            float outerW = nuclearPeak ? 0.14f : 0.048f;
            float coreW = nuclearPeak ? 0.055f : 0.022f;

            // Outer blazing Ultra-Orange glow sheath around each rod
            drawRodQuad(vc, mat, 0.08f, rodLen, outerW, 1.0f, 0.42f, 0.0f, 0.78f * intensity);
            // Mid sun-gold overexposed layer
            drawRodQuad(vc, mat, 0.08f, rodLen * 0.94f, outerW * 0.65f, 1.0f, 0.78f, 0.12f, 0.90f * intensity);
            // White-hot incandescent rod core!
            drawRodQuad(vc, mat, 0.08f, rodLen * 0.88f, coreW, 1.0f, 0.98f, 0.82f, 0.98f * Math.max(0.45f, intensity));

            // Crossed 90° plane so rods look bright & volumetric from side angles too
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            Matrix4f matSide = poseStack.last().pose();
            drawRodQuad(vc, matSide, 0.08f, rodLen, outerW * 0.85f, 1.0f, 0.48f, 0.0f, 0.65f * intensity);
            drawRodQuad(vc, matSide, 0.08f, rodLen * 0.88f, coreW, 1.0f, 0.96f, 0.75f, 0.85f * Math.max(0.45f, intensity));

            poseStack.popPose();
        }
        poseStack.popPose();

        // 2. Massive Camera-Facing Blinding UO Orange Atmospheric Bloom & Solar Flare!
        poseStack.pushPose();
        poseStack.translate(0.5, 0.62, 0.5);
        poseStack.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        Matrix4f camMat = poseStack.last().pose();

        // Huge soft atmospheric orange light-pollution wash (fills the dark scene with orange glow like the video!)
        float washRadius = nuclearPeak ? 2.55f : 0.85f;
        drawRadialGlow(vc, camMat, washRadius, 1.0f, 0.44f, 0.0f, nuclearPeak ? 0.52f : 0.14f);

        // Dense mid amber-gold bloom halo
        float midRadius = nuclearPeak ? 1.45f : 0.52f;
        drawRadialGlow(vc, camMat, midRadius, 1.0f, 0.72f, 0.08f, nuclearPeak ? 0.76f : 0.22f);

        // Blinding white-yellow overexposed core flash on nuclear peaks!
        if (nuclearPeak) {
            drawRadialGlow(vc, camMat, 0.72f, 1.0f, 0.97f, 0.75f, 0.92f);

            // Sharp dazzling horizontal + diagonal solar lens flare spikes
            float flareLen = 1.95f;
            drawStarSpike(vc, camMat, flareLen, 1.0f, 0.62f, 0.05f, 0.72f);
            poseStack.mulPose(Axis.ZP.rotationDegrees(30.0f));
            drawStarSpike(vc, poseStack.last().pose(), flareLen * 0.75f, 1.0f, 0.92f, 0.45f, 0.65f);
        }

        poseStack.popPose();
    }

    private static void drawRodQuad(VertexConsumer vc, Matrix4f mat, float yStart, float yEnd, float halfW,
                                    float r, float g, float b, float alpha) {
        vc.vertex(mat, -halfW, yStart, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  halfW, yStart, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  halfW * 1.35f, yEnd, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, -halfW * 1.35f, yEnd, 0.0f).color(r, g, b, 0.0f).endVertex();
    }

    /**
     * Smooth 12-segment radial disc glow (bright center -> 0 alpha edge) using QUADS.
     */
    private static void drawRadialGlow(VertexConsumer vc, Matrix4f mat, float radius,
                                       float r, float g, float b, float centerAlpha) {
        int segs = 12;
        for (int i = 0; i < segs; i++) {
            double a1 = (2.0 * Math.PI * i) / segs;
            double a2 = (2.0 * Math.PI * (i + 1)) / segs;
            float x1 = (float) Math.cos(a1) * radius;
            float y1 = (float) Math.sin(a1) * radius;
            float x2 = (float) Math.cos(a2) * radius;
            float y2 = (float) Math.sin(a2) * radius;
            vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(mat, x2, y2, 0.0f).color(r, g, b, 0.0f).endVertex();
            vc.vertex(mat, x1, y1, 0.0f).color(r, g, b, 0.0f).endVertex();
        }
    }

    private static void drawStarSpike(VertexConsumer vc, Matrix4f mat, float size,
                                      float r, float g, float b, float alpha) {
        float thin = size * 0.11f;
        vc.vertex(mat, -size, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f, -thin, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  size, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f,  thin, 0.0f).color(r, g, b, alpha).endVertex();

        vc.vertex(mat, 0.0f, -size, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat,  thin, 0.0f, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat, 0.0f,  size, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, -thin, 0.0f, 0.0f).color(r, g, b, alpha).endVertex();
    }

    @Override
    public boolean shouldRenderOffScreen(PeacockLightBlockEntity be) {
        return true;
    }
}
