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
 * Renders ultra-bright, eye-searing high-frequency additive strobe fan beams and blinding glare
 * around the 厄介孔雀燈 (Peacock Strobe Light).
 */
public class PeacockLightRenderer implements BlockEntityRenderer<PeacockLightBlockEntity> {

    private static final float[][] STROBE_PALETTE = {
            {1.0f, 1.0f, 1.0f},   // Blinding Pure White
            {1.0f, 0.08f, 0.65f}, // Neon Magenta
            {1.0f, 1.0f, 1.0f},   // Blinding Pure White
            {0.05f, 0.95f, 1.0f}, // Electric Cyan
            {1.0f, 0.95f, 0.05f}, // Dazzling Yellow
            {1.0f, 1.0f, 1.0f},   // Blinding Pure White
            {0.15f, 1.0f, 0.25f}, // Acid Lime
            {1.0f, 0.30f, 0.02f}, // Ultra Orange
            {0.72f, 0.15f, 1.0f}, // UV Violet
            {1.0f, 1.0f, 1.0f}    // Blinding Pure White
    };

    public PeacockLightRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PeacockLightBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(PeacockLightBlock.LIT) || !state.getValue(PeacockLightBlock.LIT)) {
            return;
        }

        // Ultra-high-frequency strobe clock (~35 Hz color switch + ~60 Hz intensity pulse!)
        long ms = System.nanoTime() / 1_000_000L;
        int strobeStep = (int) ((ms / 28L) % STROBE_PALETTE.length);
        int subFlash = (int) ((ms / 16L) % 2L);
        float pulse = subFlash == 0 ? 1.0f : 0.72f;

        float[] primary = STROBE_PALETTE[strobeStep];
        float[] secondary = STROBE_PALETTE[(strobeStep + 3) % STROBE_PALETTE.length];

        Direction facing = state.hasProperty(HorizontalDecorBlock.FACING)
                ? state.getValue(HorizontalDecorBlock.FACING)
                : Direction.NORTH;

        VertexConsumer vc = bufferSource.getBuffer(RenderType.lightning());

        // 1. Blazing additive 7-ray peacock fan beams radiating outward from the handle!
        poseStack.pushPose();
        poseStack.translate(0.5, 0.28, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        float[] rayAngles = {-56f, -38f, -20f, 0f, 20f, 38f, 56f};
        for (int i = 0; i < rayAngles.length; i++) {
            float[] c = STROBE_PALETTE[(strobeStep + i) % STROBE_PALETTE.length];
            float rayLen = (0.95f + 0.38f * ((i + subFlash) % 2)) * pulse;
            float baseW = 0.055f;
            float tipW = 0.24f * pulse;

            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(rayAngles[i]));
            Matrix4f mat = poseStack.last().pose();

            // Double-crossed additive glow beam quads for vivid 3D volumetric glare
            drawBeamQuad(vc, mat, baseW, tipW, rayLen, c[0], c[1], c[2], 0.85f * pulse, false);
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            drawBeamQuad(vc, poseStack.last().pose(), baseW, tipW, rayLen, 1.0f, 1.0f, 1.0f, 0.65f * pulse, false);
            poseStack.popPose();
        }
        poseStack.popPose();

        // 2. Blinding billboard starburst flare facing the player's camera!
        poseStack.pushPose();
        poseStack.translate(0.5, 0.62, 0.5);
        poseStack.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        float spin = (ms % 1200L) * 0.3f;
        poseStack.mulPose(Axis.ZP.rotationDegrees(spin));

        float flareRadius = (subFlash == 0 ? 1.15f : 0.72f);
        Matrix4f flareMat = poseStack.last().pose();

        // Layer 1: Outer blinding colored strobe halo
        drawStarQuad(vc, flareMat, flareRadius, secondary[0], secondary[1], secondary[2], 0.55f);
        // Layer 2: Rotated cross starburst spike
        poseStack.mulPose(Axis.ZP.rotationDegrees(45.0f));
        drawStarQuad(vc, poseStack.last().pose(), flareRadius * 0.92f, primary[0], primary[1], primary[2], 0.65f);
        // Layer 3: Pure white over-exposed blinding core flash!
        drawStarQuad(vc, poseStack.last().pose(), flareRadius * 0.58f, 1.0f, 1.0f, 1.0f, 0.92f);

        poseStack.popPose();
    }

    private static void drawBeamQuad(VertexConsumer vc, Matrix4f mat, float baseW, float tipW, float len,
                                     float r, float g, float b, float a, boolean unused) {
        vc.vertex(mat, -baseW, 0.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a).endVertex();
        vc.vertex(mat,  baseW, 0.0f, 0.0f).color(1.0f, 1.0f, 1.0f, a).endVertex();
        vc.vertex(mat,  tipW,  len,  0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, -tipW,  len,  0.0f).color(r, g, b, 0.0f).endVertex();
    }

    private static void drawStarQuad(VertexConsumer vc, Matrix4f mat, float size,
                                     float r, float g, float b, float alpha) {
        float thin = size * 0.14f;
        // Horizontal flare spike (center bright -> tips transparent)
        vc.vertex(mat, -size, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f, -thin, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  size, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f,  thin, 0.0f).color(r, g, b, alpha).endVertex();
        // Vertical flare spike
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
