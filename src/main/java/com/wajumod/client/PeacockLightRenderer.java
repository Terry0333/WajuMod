package com.wajumod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wajumod.block.HorizontalDecorBlock;
import com.wajumod.block.PeacockLightBlock;
import com.wajumod.block.PeacockLightMode;
import com.wajumod.block.entity.PeacockLightBlockEntity;
import com.wajumod.config.WajuClientConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4f;

/**
 * Ultra-Overexposed Concert Kujaku (厄介孔雀燈) Renderer!
 *
 * Features:
 * 1. Full-bright pure dead-white (#FFFFFF) incandescent core on all 11 fan rods (immune to darkness!)
 * 2. 4 overlapping Additive Blending (SRC_ALPHA, ONE, depth-write OFF) bloom layers per rod & global aura
 *    engulfing the entire peacock light in nuclear overexposure!
 * 3. Huge camera-facing Anamorphic Horizontal Lens Flare bar + 6-point Cross Starburst!
 * 4. Volumetric floor/room additive strobe light-splash drenching nearby dolls & blocks in vivid color!
 * 5. 3 Modes:
 *    - STROBE: violent 1-2 tick #FFFFFF <-> high-saturation fluorescent color strobe
 *    - RAINBOW_CHAOS: each of the 11 rods independently flashes random neon colors every 1-2 ticks
 *    - BAND_OVERDRIVE: steady maximum-overexposure in any of 11 BanG Dream! support colors
 * 6. Automatically softens smoothly when Eye-Safe Mode (K key) is enabled!
 */
public class PeacockLightRenderer implements BlockEntityRenderer<PeacockLightBlockEntity> {

    private static final int ROD_COUNT = 11;
    private static final float FAN_MIN_DEG = -82.0f;
    private static final float FAN_MAX_DEG = 82.0f;

    public PeacockLightRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PeacockLightBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = be.getBlockState();
        if (!state.hasProperty(PeacockLightBlock.LIT) || !state.getValue(PeacockLightBlock.LIT)) {
            return;
        }

        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        int mode = be.getMode();
        int colorIdx = be.getColorIndex();
        boolean eyeSafe = WajuClientConfig.isEyeSafeMode();

        long gameTick = (level != null) ? level.getGameTime() : (System.nanoTime() / 50_000_000L);
        float smoothTime = (gameTick % 100000L) + partialTick;
        long posSeed = pos.asLong();

        // Determine base RGB color for global bloom & instantaneous strobe envelope
        PeacockLightMode.BandColor bandColor = PeacockLightMode.getBandColor(colorIdx);
        float baseR = bandColor.r();
        float baseG = bandColor.g();
        float baseB = bandColor.b();

        float intensity;
        float whiteMix; // How strongly this frame snaps toward pure dead-white #FFFFFF overexposure
        boolean nuclearPeak;

        if (mode == PeacockLightMode.MODE_STROBE) {
            if (eyeSafe) {
                // Calm smooth breathing in Eye-Safe mode (0.65..0.95, zero rapid strobe!)
                float wave = 0.5f + 0.5f * (float) Math.sin(smoothTime * 0.16f);
                intensity = 0.65f + 0.30f * wave;
                whiteMix = 0.25f * wave;
                nuclearPeak = false;
            } else {
                // Violent 1-2 tick high-frequency strobe:
                // step 0: NUCLEAR DEAD-WHITE #FFFFFF FLASH!
                // step 1: ULTRA-SATURATED FLUORESCENT COLOR BLAST!
                // step 2: SHARP BRIEF DARK DIP (contrast reset that makes the next flash sear your eyes!)
                // step 3: NUCLEAR DEAD-WHITE #FFFFFF FLASH!
                // step 4: SHARP BRIEF DARK DIP
                int phase = (int) (Math.floorMod(gameTick, 5L));
                switch (phase) {
                    case 0, 3 -> {
                        intensity = 1.25f;
                        whiteMix = 0.88f;
                        nuclearPeak = true;
                    }
                    case 1 -> {
                        intensity = 1.08f;
                        whiteMix = 0.22f;
                        nuclearPeak = true;
                    }
                    default -> {
                        // Brief dim dip -> crisp 11 rods visible for 1 tick before next nuclear flash!
                        intensity = 0.14f;
                        whiteMix = 0.0f;
                        nuclearPeak = false;
                    }
                }
            }
        } else if (mode == PeacockLightMode.MODE_RAINBOW_CHAOS) {
            if (eyeSafe) {
                float hue = ((smoothTime * 0.015f) % 1.0f);
                int rgb = hsvToRgb(hue, 0.85f, 1.0f);
                baseR = ((rgb >> 16) & 0xFF) / 255.0f;
                baseG = ((rgb >> 8) & 0xFF) / 255.0f;
                baseB = (rgb & 0xFF) / 255.0f;
                intensity = 0.78f;
                whiteMix = 0.20f;
                nuclearPeak = false;
            } else {
                // Every 1 tick chaotic dominant neon color + nuclear white spikes!
                int domRgb = PeacockLightMode.chaosColorForRod(posSeed, 99, gameTick);
                baseR = ((domRgb >> 16) & 0xFF) / 255.0f;
                baseG = ((domRgb >> 8) & 0xFF) / 255.0f;
                baseB = (domRgb & 0xFF) / 255.0f;
                int phase = (int) (Math.floorMod(gameTick, 3L));
                if (phase == 0) {
                    intensity = 1.25f;
                    whiteMix = 0.70f;
                    nuclearPeak = true;
                } else if (phase == 1) {
                    intensity = 1.05f;
                    whiteMix = 0.15f;
                    nuclearPeak = true;
                } else {
                    intensity = 0.42f;
                    whiteMix = 0.05f;
                    nuclearPeak = false;
                }
            }
        } else {
            // MODE_BAND_OVERDRIVE: Steady maximum overexposed support color!
            float hum = eyeSafe ? 0.0f : 0.06f * (float) Math.sin(smoothTime * 1.4f);
            intensity = (eyeSafe ? 0.82f : 1.12f) + hum;
            whiteMix = 0.32f;
            nuclearPeak = !eyeSafe;
        }

        // Report active light to direct-gaze blinding screen overlay!
        float repR = lerp(baseR, 1.0f, whiteMix * 0.65f);
        float repG = lerp(baseG, 1.0f, whiteMix * 0.65f);
        float repB = lerp(baseB, 1.0f, whiteMix * 0.65f);
        PeacockGlareOverlay.reportActiveLight(
                pos,
                pos.getX() + 0.5, pos.getY() + 0.66, pos.getZ() + 0.5,
                mode, repR, repG, repB, intensity, nuclearPeak
        );

        Direction facing = state.hasProperty(HorizontalDecorBlock.FACING)
                ? state.getValue(HorizontalDecorBlock.FACING)
                : Direction.NORTH;

        // =====================================================================
        // PASS 1: FULL-BRIGHT SOLID DEAD-WHITE (#FFFFFF) ROD CORES (11 RODS!)
        // Completely ignores ambient darkness so rod cores ALWAYS burn dead-white!
        // =====================================================================
        VertexConsumer solidVc = bufferSource.getBuffer(PeacockGlowRenderTypes.solidFullBright());
        poseStack.pushPose();
        poseStack.translate(0.5, 0.27, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        float coreBright = Math.max(0.55f, Math.min(1.0f, 0.72f + 0.35f * intensity));
        for (int i = 0; i < ROD_COUNT; i++) {
            float frac = i / (float) (ROD_COUNT - 1);
            float deg = FAN_MIN_DEG + frac * (FAN_MAX_DEG - FAN_MIN_DEG);

            float rr = baseR, rg = baseG, rb = baseB;
            if (mode == PeacockLightMode.MODE_RAINBOW_CHAOS && !eyeSafe) {
                int rodRgb = PeacockLightMode.chaosColorForRod(posSeed, i, gameTick);
                rr = ((rodRgb >> 16) & 0xFF) / 255.0f;
                rg = ((rodRgb >> 8) & 0xFF) / 255.0f;
                rb = (rodRgb & 0xFF) / 255.0f;
            }
            // Core is dead-white #FFFFFF when lit, with slightest color edge tint on dips
            float cr = lerp(rr, 1.0f, Math.max(0.75f, whiteMix)) * coreBright;
            float cg = lerp(rg, 1.0f, Math.max(0.75f, whiteMix)) * coreBright;
            float cb = lerp(rb, 1.0f, Math.max(0.75f, whiteMix)) * coreBright;

            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(deg));

            float rodLen = 0.78f + (nuclearPeak ? 0.14f : 0.0f);
            float coreW = nuclearPeak ? 0.036f : 0.025f;
            drawSolidCoreRod(solidVc, poseStack.last().pose(), 0.06f, rodLen, coreW, cr, cg, cb);
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            drawSolidCoreRod(solidVc, poseStack.last().pose(), 0.06f, rodLen, coreW, cr, cg, cb);

            poseStack.popPose();
        }
        poseStack.popPose();

        // =====================================================================
        // PASS 2: MULTI-LAYER ADDITIVE OVEREXPOSURE (RODS + 4-LAYER BLOOM + LENS FLARE + FLOOR SPLASH!)
        // Uses SRC_ALPHA, ONE with depth-write OFF so layers sum directly into nuclear #FFFFFF!
        // =====================================================================
        VertexConsumer addVc = bufferSource.getBuffer(PeacockGlowRenderTypes.additiveBloom());
        float clampedInt = Math.min(1.25f, intensity);

        // 2A. Per-rod 3-layer additive high-saturation glow sheaths (all 11 fan rods!)
        poseStack.pushPose();
        poseStack.translate(0.5, 0.27, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        for (int i = 0; i < ROD_COUNT; i++) {
            float frac = i / (float) (ROD_COUNT - 1);
            float deg = FAN_MIN_DEG + frac * (FAN_MAX_DEG - FAN_MIN_DEG);

            float rr = baseR, rg = baseG, rb = baseB;
            float rodInt = clampedInt;
            if (mode == PeacockLightMode.MODE_RAINBOW_CHAOS) {
                if (eyeSafe) {
                    float h = ((smoothTime * 0.015f + frac * 0.85f) % 1.0f);
                    int rgb = hsvToRgb(h, 0.90f, 1.0f);
                    rr = ((rgb >> 16) & 0xFF) / 255.0f;
                    rg = ((rgb >> 8) & 0xFF) / 255.0f;
                    rb = (rgb & 0xFF) / 255.0f;
                } else {
                    // Every single rod independently strobes a random neon color every 1 tick!
                    int rodRgb = PeacockLightMode.chaosColorForRod(posSeed, i, gameTick);
                    rr = ((rodRgb >> 16) & 0xFF) / 255.0f;
                    rg = ((rodRgb >> 8) & 0xFF) / 255.0f;
                    rb = (rodRgb & 0xFF) / 255.0f;
                    // Per-rod rapid intensity jitter so rods flicker wildly out of sync
                    boolean rodOn = (((posSeed + i * 7L + gameTick) & 3L) != 0L);
                    rodInt = rodOn ? 1.20f : 0.25f;
                }
            }

            float hotR = lerp(rr, 1.0f, 0.65f);
            float hotG = lerp(rg, 1.0f, 0.65f);
            float hotB = lerp(rb, 1.0f, 0.65f);

            poseStack.pushPose();
            poseStack.mulPose(Axis.ZP.rotationDegrees(deg));
            Matrix4f mFront = poseStack.last().pose();

            float rodLen = nuclearPeak ? 1.05f : 0.82f;
            float w1 = nuclearPeak ? 0.070f : 0.042f;
            float w2 = nuclearPeak ? 0.165f : 0.080f;
            float w3 = nuclearPeak ? 0.300f : 0.130f;

            // Layer 1: White-hot inner sheath
            drawGlowRod(addVc, mFront, 0.04f, rodLen * 0.92f, w1, 1.0f, 1.0f, 1.0f, Math.min(1.0f, 0.92f * rodInt));
            // Layer 2: Hot bright neon sheath
            drawGlowRod(addVc, mFront, 0.03f, rodLen, w2, hotR, hotG, hotB, Math.min(1.0f, 0.78f * rodInt));
            // Layer 3: Huge high-saturation aura sheath merging all 11 rods into a wall of light!
            drawGlowRod(addVc, mFront, 0.02f, rodLen * 1.12f, w3, rr, rg, rb, Math.min(1.0f, 0.56f * rodInt));

            // Crossed 90° plane so volumetric glow is blinding from side angles too!
            poseStack.mulPose(Axis.YP.rotationDegrees(90.0f));
            Matrix4f mSide = poseStack.last().pose();
            drawGlowRod(addVc, mSide, 0.04f, rodLen * 0.92f, w1, 1.0f, 1.0f, 1.0f, Math.min(1.0f, 0.82f * rodInt));
            drawGlowRod(addVc, mSide, 0.03f, rodLen, w2 * 0.92f, rr, rg, rb, Math.min(1.0f, 0.66f * rodInt));

            poseStack.popPose();
        }
        poseStack.popPose();

        // 2B. 4-LAYER MASSIVE CAMERA-FACING ADDITIVE BLOOM + ANAMORPHIC LENS FLARE & CROSS STARBURST!
        // Glow area is large enough to completely engulf the entire Peacock Light!
        poseStack.pushPose();
        poseStack.translate(0.5, 0.64, 0.5);
        poseStack.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        Matrix4f camMat = poseStack.last().pose();

        float bloomScale = eyeSafe ? 0.65f : 1.0f;
        float glowR = lerp(baseR, 1.0f, whiteMix * 0.45f);
        float glowG = lerp(baseG, 1.0f, whiteMix * 0.45f);
        float glowB = lerp(baseB, 1.0f, whiteMix * 0.45f);

        // Layer 4 (Outermost): Enormous atmospheric light-pollution wash engulfing the surrounding area!
        float r4 = (nuclearPeak ? 4.30f : 1.85f) * bloomScale;
        drawRadialGlow(addVc, camMat, r4, baseR, baseG, baseB, Math.min(1.0f, (nuclearPeak ? 0.48f : 0.16f) * clampedInt));

        // Layer 3: Huge high-saturation neon halo completely covering the entire peacock fan!
        float r3 = (nuclearPeak ? 2.75f : 1.25f) * bloomScale;
        drawRadialGlow(addVc, camMat, r3, glowR, glowG, glowB, Math.min(1.0f, (nuclearPeak ? 0.72f : 0.28f) * clampedInt));

        // Layer 2: Blazing white-tinted hot flare halo
        float r2 = (nuclearPeak ? 1.65f : 0.78f) * bloomScale;
        drawRadialGlow(addVc, camMat, r2,
                lerp(baseR, 1.0f, 0.68f), lerp(baseG, 1.0f, 0.68f), lerp(baseB, 1.0f, 0.68f),
                Math.min(1.0f, (nuclearPeak ? 0.88f : 0.40f) * clampedInt));

        // Layer 1 (Innermost): Seared dead-white #FFFFFF nuclear core hotspot!
        float r1 = (nuclearPeak ? 1.05f : 0.45f) * bloomScale;
        drawRadialGlow(addVc, camMat, r1, 1.0f, 1.0f, 1.0f, Math.min(1.0f, (nuclearPeak ? 0.98f : 0.55f) * clampedInt));

        // Long Anamorphic Horizontal Lens Flare Bar (長條狀鏡頭炫光 — blown-out smartphone camera look!)
        if (clampedInt > 0.30f) {
            float barLen = (nuclearPeak ? 5.20f : 2.40f) * bloomScale;
            float barHalfH = (nuclearPeak ? 0.24f : 0.11f) * bloomScale;
            drawAnamorphicStreak(addVc, camMat, barLen, barHalfH, baseR, baseG, baseB, Math.min(1.0f, 0.75f * clampedInt));
            drawAnamorphicStreak(addVc, camMat, barLen * 0.72f, barHalfH * 0.42f, 1.0f, 1.0f, 1.0f, Math.min(1.0f, 0.96f * clampedInt));

            // Crisp Cross Starburst (十字星芒) + Subtle Diagonal Diffraction Spikes!
            float starSize = (nuclearPeak ? 3.25f : 1.55f) * bloomScale;
            drawCrossStarburst(addVc, camMat, starSize, glowR, glowG, glowB, Math.min(1.0f, 0.78f * clampedInt));
            drawCrossStarburst(addVc, camMat, starSize * 0.68f, 1.0f, 1.0f, 1.0f, Math.min(1.0f, 0.95f * clampedInt));

            if (nuclearPeak) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(45.0f));
                Matrix4f diagMat = poseStack.last().pose();
                drawCrossStarburst(addVc, diagMat, starSize * 0.72f,
                        lerp(baseR, 1.0f, 0.55f), lerp(baseG, 1.0f, 0.55f), lerp(baseB, 1.0f, 0.55f), 0.70f);
            }
        }
        poseStack.popPose();

        // 2C. VOLUMETRIC FLOOR / ROOM ADDITIVE LIGHT-SPLASH (Instant 1-2 tick wide environmental glare!)
        // Floods the ground, floor mats, and surrounding plushies in blazing colored light!
        if (clampedInt > 0.20f) {
            poseStack.pushPose();
            poseStack.translate(0.5, 0.035, 0.5);
            Matrix4f floorMat = poseStack.last().pose();
            float splashRadius = (nuclearPeak ? 7.20f : 3.20f) * bloomScale;
            float splashAlpha = Math.min(0.60f, (nuclearPeak ? 0.46f : 0.16f) * clampedInt);
            drawFloorLightSplash(addVc, floorMat, splashRadius, baseR, baseG, baseB, splashAlpha);
            drawFloorLightSplash(addVc, floorMat, splashRadius * 0.42f, 1.0f, 1.0f, 1.0f, splashAlpha * 0.75f);
            poseStack.popPose();
        }
    }

    private static void drawSolidCoreRod(VertexConsumer vc, Matrix4f mat, float yStart, float yEnd, float halfW,
                                         float r, float g, float b) {
        vc.vertex(mat, -halfW, yStart, 0.0f).color(r, g, b, 1.0f).endVertex();
        vc.vertex(mat,  halfW, yStart, 0.0f).color(r, g, b, 1.0f).endVertex();
        vc.vertex(mat,  halfW * 0.90f, yEnd, 0.0f).color(r, g, b, 1.0f).endVertex();
        vc.vertex(mat, -halfW * 0.90f, yEnd, 0.0f).color(r, g, b, 1.0f).endVertex();
    }

    private static void drawGlowRod(VertexConsumer vc, Matrix4f mat, float yStart, float yEnd, float halfW,
                                    float r, float g, float b, float alpha) {
        vc.vertex(mat, -halfW, yStart, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  halfW, yStart, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  halfW * 1.45f, yEnd, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, -halfW * 1.45f, yEnd, 0.0f).color(r, g, b, 0.0f).endVertex();
    }

    private static void drawRadialGlow(VertexConsumer vc, Matrix4f mat, float radius,
                                       float r, float g, float b, float centerAlpha) {
        int segs = 16;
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

    private static void drawFloorLightSplash(VertexConsumer vc, Matrix4f mat, float radius,
                                             float r, float g, float b, float centerAlpha) {
        int segs = 16;
        for (int i = 0; i < segs; i++) {
            double a1 = (2.0 * Math.PI * i) / segs;
            double a2 = (2.0 * Math.PI * (i + 1)) / segs;
            float x1 = (float) Math.cos(a1) * radius;
            float z1 = (float) Math.sin(a1) * radius;
            float x2 = (float) Math.cos(a2) * radius;
            float z2 = (float) Math.sin(a2) * radius;
            vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, centerAlpha).endVertex();
            vc.vertex(mat, x2, 0.0f, z2).color(r, g, b, 0.0f).endVertex();
            vc.vertex(mat, x1, 0.0f, z1).color(r, g, b, 0.0f).endVertex();
        }
    }

    private static void drawAnamorphicStreak(VertexConsumer vc, Matrix4f mat, float halfW, float halfH,
                                             float r, float g, float b, float alpha) {
        // Left tapering half-diamond + Right tapering half-diamond
        vc.vertex(mat, -halfW, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f, -halfH, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  halfW, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f,  halfH, 0.0f).color(r, g, b, alpha).endVertex();
    }

    private static void drawCrossStarburst(VertexConsumer vc, Matrix4f mat, float size,
                                           float r, float g, float b, float alpha) {
        float thin = size * 0.075f;
        // Horizontal spike
        vc.vertex(mat, -size, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f, -thin, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat,  size, 0.0f, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, 0.0f,  thin, 0.0f).color(r, g, b, alpha).endVertex();
        // Vertical spike
        vc.vertex(mat, 0.0f, -size, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat,  thin, 0.0f, 0.0f).color(r, g, b, alpha).endVertex();
        vc.vertex(mat, 0.0f,  size, 0.0f).color(r, g, b, 0.0f).endVertex();
        vc.vertex(mat, -thin, 0.0f, 0.0f).color(r, g, b, alpha).endVertex();
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * Math.max(0.0f, Math.min(1.0f, t));
    }

    private static int hsvToRgb(float h, float s, float v) {
        float c = v * s;
        float x = c * (1.0f - Math.abs((h * 6.0f) % 2.0f - 1.0f));
        float m = v - c;
        float r, g, b;
        int sector = (int) (h * 6.0f) % 6;
        switch (sector) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        int ir = Math.min(255, Math.round((r + m) * 255));
        int ig = Math.min(255, Math.round((g + m) * 255));
        int ib = Math.min(255, Math.round((b + m) * 255));
        return (ir << 16) | (ig << 8) | ib;
    }

    @Override
    public boolean shouldRenderOffScreen(PeacockLightBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
