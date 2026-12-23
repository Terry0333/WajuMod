package com.wajumod.client;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.wajumod.WajuMod;
import com.wajumod.block.PeacockLightMode;
import com.wajumod.config.WajuClientConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Camera;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Direct-Gaze Retinal Blinding Effect + Camera Micro-Shake + Retinal Afterimage + Eye-Safe Toggle!
 *
 * When a player looks directly at an active Peacock Light up close (with verified line-of-sight!)
 * or violently waves a Peacock Light in their hand:
 * - Renders a high-frequency flashing blinding #FFFFFF whiteout + color-tinted glare overlay
 * - Projects an additive radial lens-flare & screen-spanning anamorphic streak right on the lamp's screen spot
 * - Builds up a brief lingering retinal afterimage bloom that slowly fades after looking away
 * - Applies a crisp subtle camera micro-shake on nuclear strobe blasts
 * - Respects Eye-Safe Mode (default K key / wajumod-client.toml) to protect photosensitive players!
 */
@Mod.EventBusSubscriber(modid = WajuMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class PeacockGlareOverlay {

    public static final KeyMapping TOGGLE_EYE_SAFE_KEY = new KeyMapping(
            "key.wajumod.toggle_eye_safe",
            GLFW.GLFW_KEY_K,
            "key.categories.wajumod"
    );

    private static final double MAX_BLIND_RANGE = 16.0;
    private static final double MAX_BLIND_RANGE_SQ = MAX_BLIND_RANGE * MAX_BLIND_RANGE;

    private static final class ActiveLightRecord {
        double x, y, z;
        int mode;
        float r, g, b;
        float intensity;
        boolean nuclearPeak;
        boolean hasLineOfSight = true;
        long lastSeenNano;
    }

    private static final Map<BlockPos, ActiveLightRecord> ACTIVE_LIGHTS = new ConcurrentHashMap<>();

    // Hand-wave burst state (triggered when waving PeacockLightItem in air!)
    private static int handWaveTicks = 0;
    private static int handWaveMode = PeacockLightMode.MODE_STROBE;
    private static int handWaveColorIdx = 0;

    // Live retinal glare & afterimage persistence state
    private static float currentGlare = 0.0f;
    private static float afterimageBurn = 0.0f;
    private static float glareR = 1.0f, glareG = 0.55f, glareB = 0.1f;
    private static float afterR = 1.0f, afterG = 0.85f, afterB = 0.7f;
    private static boolean hasProjectedSpot = false;
    private static float spotNormX = 0.5f, spotNormY = 0.5f;
    private static float spotStrength = 0.0f;

    public static void reportActiveLight(BlockPos pos, double x, double y, double z,
                                         int mode, float r, float g, float b,
                                         float intensity, boolean nuclearPeak) {
        ActiveLightRecord rec = ACTIVE_LIGHTS.computeIfAbsent(pos.immutable(), k -> new ActiveLightRecord());
        rec.x = x;
        rec.y = y;
        rec.z = z;
        rec.mode = mode;
        rec.r = r;
        rec.g = g;
        rec.b = b;
        rec.intensity = intensity;
        rec.nuclearPeak = nuclearPeak;
        rec.lastSeenNano = System.nanoTime();
    }

    public static void triggerHandWave(int mode, int colorIndex) {
        handWaveTicks = 22; // ~1.1 seconds of violent handheld strobe blast!
        handWaveMode = PeacockLightMode.clampMode(mode);
        handWaveColorIdx = PeacockLightMode.clampColor(colorIndex);
    }

    public static void reset() {
        ACTIVE_LIGHTS.clear();
        handWaveTicks = 0;
        currentGlare = 0.0f;
        afterimageBurn = 0.0f;
        hasProjectedSpot = false;
        spotStrength = 0.0f;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();

        // Handle K-key Eye-Safe Mode toggle live in-game!
        while (TOGGLE_EYE_SAFE_KEY.consumeClick()) {
            boolean enabled = WajuClientConfig.toggleEyeSafeMode();
            if (mc.player != null) {
                mc.player.displayClientMessage(
                        Component.literal(enabled
                                ? "🛡️ 厄介孔雀燈【護眼模式】已開啟（降低閃爍頻率與螢幕刺眼白光）"
                                : "⚡ 厄介孔雀燈【護眼模式】已關閉（全功率直視致盲爆閃啟動！）")
                                .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.GOLD),
                        true);
            }
        }

        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }

        if (handWaveTicks > 0) {
            handWaveTicks--;
        }

        // Prune stale light records (> 300ms since last rendered) & update line-of-sight once per tick!
        long nowNano = System.nanoTime();
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        Level level = mc.level;

        Iterator<Map.Entry<BlockPos, ActiveLightRecord>> it = ACTIVE_LIGHTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<BlockPos, ActiveLightRecord> entry = it.next();
            ActiveLightRecord rec = entry.getValue();
            if (nowNano - rec.lastSeenNano > 300_000_000L) {
                it.remove();
                continue;
            }
            double dx = rec.x - camPos.x;
            double dy = rec.y - camPos.y;
            double dz = rec.z - camPos.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > MAX_BLIND_RANGE_SQ) {
                rec.hasLineOfSight = false;
                continue;
            }
            // Raycast line-of-sight so walls genuinely block blinding glare!
            Vec3 target = new Vec3(rec.x, rec.y, rec.z);
            BlockHitResult hit = level.clip(new ClipContext(
                    camPos, target, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
            rec.hasLineOfSight = (hit.getType() == HitResult.Type.MISS)
                    || hit.getBlockPos().equals(entry.getKey());
        }

        // Update lingering retinal afterimage burn (builds fast when blinded, decays over ~2s when looking away!)
        boolean eyeSafe = WajuClientConfig.isEyeSafeMode();
        if (eyeSafe) {
            afterimageBurn *= 0.80f;
        } else {
            if (currentGlare > 0.35f) {
                afterimageBurn = Math.min(0.42f, afterimageBurn + (currentGlare - 0.25f) * 0.14f);
                afterR = afterR * 0.7f + glareR * 0.3f;
                afterG = afterG * 0.7f + glareG * 0.3f;
                afterB = afterB * 0.7f + glareB * 0.3f;
            } else {
                afterimageBurn *= 0.935f;
                if (afterimageBurn < 0.004f) afterimageBurn = 0.0f;
            }
        }
    }

    @SubscribeEvent
    public static void onCameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (WajuClientConfig.isEyeSafeMode()) return;
        float mult = WajuClientConfig.getScreenGlareIntensity();
        if (mult <= 0.01f) return;

        // Subtle high-frequency optical flinch micro-shake when blasted up close or waving!
        float shock = Math.max(0.0f, currentGlare - 0.32f) * mult;
        if (shock <= 0.01f) return;

        double t = (System.nanoTime() / 1_000_000.0) * 0.065;
        float amp = Math.min(0.95f, shock * 1.15f);
        float dYaw   = (float) (Math.sin(t * 1.9) * amp * 0.55f);
        float dPitch = (float) (Math.cos(t * 2.3) * amp * 0.48f);
        float dRoll  = (float) (Math.sin(t * 3.1) * amp * 0.85f);

        event.setYaw(event.getYaw() + dYaw);
        event.setPitch(event.getPitch() + dPitch);
        event.setRoll(event.getRoll() + dRoll);
    }

    @SubscribeEvent
    public static void onRenderGuiOverlay(RenderGuiOverlayEvent.Post event) {
        if (!event.getOverlay().id().equals(VanillaGuiOverlay.HOTBAR.id())) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        float configMult = WajuClientConfig.getScreenGlareIntensity();
        if (configMult <= 0.001f) {
            currentGlare = 0.0f;
            return;
        }

        boolean eyeSafe = WajuClientConfig.isEyeSafeMode();
        int screenW = event.getGuiGraphics().guiWidth();
        int screenH = event.getGuiGraphics().guiHeight();

        // 1. Evaluate all visible nearby Peacock Lights relative to camera gaze!
        Camera cam = mc.gameRenderer.getMainCamera();
        Vec3 camPos = cam.getPosition();
        Vector3f lookF = cam.getLookVector();
        Vector3f leftF = cam.getLeftVector();
        Vector3f upF   = cam.getUpVector();
        Vec3 look = new Vec3(lookF.x(), lookF.y(), lookF.z()).normalize();
        Vec3 right = new Vec3(-leftF.x(), -leftF.y(), -leftF.z()).normalize();
        Vec3 up = new Vec3(upF.x(), upF.y(), upF.z()).normalize();

        double fovRad = Math.toRadians(Math.max(30.0, mc.options.fov().get()));
        double tanHalfFovY = Math.tan(fovRad * 0.5);
        double aspect = (screenH > 0) ? ((double) screenW / (double) screenH) : 1.777;
        double tanHalfFovX = tanHalfFovY * aspect;

        float totalGlare = 0.0f;
        float accR = 0.0f, accG = 0.0f, accB = 0.0f, accW = 0.0f;
        float bestSpotScore = 0.0f;
        float bestSx = 0.5f, bestSy = 0.5f;

        for (ActiveLightRecord rec : ACTIVE_LIGHTS.values()) {
            if (!rec.hasLineOfSight) continue;
            Vec3 toLight = new Vec3(rec.x - camPos.x, rec.y - camPos.y, rec.z - camPos.z);
            double dist = toLight.length();
            if (dist < 0.05 || dist > MAX_BLIND_RANGE) continue;

            Vec3 dir = toLight.scale(1.0 / dist);
            double dot = dir.dot(look);
            if (dot <= 0.10) continue; // Behind player

            // Distance curve: ultra-blinding within 5 blocks, still dazzling out to 15 blocks
            float distFactor = (float) Math.pow(Math.max(0.0, 1.0 - dist / MAX_BLIND_RANGE), 1.35);
            if (dist < 4.5) {
                distFactor = Math.min(1.35f, distFactor * 1.35f);
            }
            // Direct gaze cone (looking straight into it hits hardest, peripheral still hurts!)
            float directGaze = (float) Math.pow(Math.max(0.0, dot), 2.8);
            float peripheral = (float) Math.pow(Math.max(0.0, dot), 0.9) * 0.28f;
            float contrib = (directGaze + peripheral) * distFactor * rec.intensity;

            totalGlare += contrib;
            accR += rec.r * contrib;
            accG += rec.g * contrib;
            accB += rec.b * contrib;
            accW += contrib;

            // Project onto 2D screen for exact light-centered screen lens flare!
            if (contrib > bestSpotScore && dot > 0.25) {
                double camZ = toLight.dot(look);
                double camX = toLight.dot(right);
                double camY = toLight.dot(up);
                float ndcX = (float) (camX / (camZ * tanHalfFovX));
                float ndcY = (float) (camY / (camZ * tanHalfFovY));
                bestSx = 0.5f + ndcX * 0.5f;
                bestSy = 0.5f - ndcY * 0.5f;
                bestSpotScore = contrib;
            }
        }

        // 2. Add violent handheld wave burst when player waves a Peacock Light!
        if (handWaveTicks > 0) {
            float decay = handWaveTicks / 22.0f;
            long tick = mc.level.getGameTime();
            float waveFlash;
            float wr, wg, wb;

            if (eyeSafe) {
                waveFlash = 0.35f * decay;
                PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(handWaveColorIdx);
                wr = bc.r(); wg = bc.g(); wb = bc.b();
            } else if (handWaveMode == PeacockLightMode.MODE_RAINBOW_CHAOS) {
                int rgb = PeacockLightMode.chaosColorForRod(42L, 7, tick);
                wr = ((rgb >> 16) & 0xFF) / 255.0f;
                wg = ((rgb >> 8) & 0xFF) / 255.0f;
                wb = (rgb & 0xFF) / 255.0f;
                waveFlash = ((tick % 2L == 0L) ? 1.15f : 0.45f) * decay;
            } else if (handWaveMode == PeacockLightMode.MODE_STROBE) {
                PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(handWaveColorIdx);
                boolean whiteFrame = (tick % 2L == 0L);
                wr = whiteFrame ? 1.0f : bc.r();
                wg = whiteFrame ? 1.0f : bc.g();
                wb = whiteFrame ? 1.0f : bc.b();
                waveFlash = (whiteFrame ? 1.25f : 0.65f) * decay;
            } else {
                PeacockLightMode.BandColor bc = PeacockLightMode.getBandColor(handWaveColorIdx);
                wr = bc.r(); wg = bc.g(); wb = bc.b();
                waveFlash = 0.90f * decay;
            }

            totalGlare += waveFlash;
            accR += wr * waveFlash;
            accG += wg * waveFlash;
            accB += wb * waveFlash;
            accW += waveFlash;

            if (waveFlash > bestSpotScore) {
                // Anchor flare right near the waving right hand!
                bestSx = 0.72f;
                bestSy = 0.66f;
                bestSpotScore = waveFlash;
            }
        }

        if (accW > 1e-4f) {
            glareR = Math.min(1.0f, accR / accW);
            glareG = Math.min(1.0f, accG / accW);
            glareB = Math.min(1.0f, accB / accW);
        }

        currentGlare = Math.min(1.35f, totalGlare * configMult);
        hasProjectedSpot = bestSpotScore > 0.08f;
        spotNormX = bestSx;
        spotNormY = bestSy;
        spotStrength = Math.min(1.25f, bestSpotScore * configMult);

        if (currentGlare < 0.01f && afterimageBurn < 0.005f) {
            return;
        }

        // 3. Render Blinding Screen-Top Glare Layers!
        Matrix4f mat = event.getGuiGraphics().pose().last().pose();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        if (eyeSafe) {
            // Eye-Safe Mode: strictly capped gentle warm tint <= 10% alpha (NO hard blinding flashes!)
            float safeAlpha = Math.min(0.10f, currentGlare * 0.09f);
            if (safeAlpha > 0.004f) {
                RenderSystem.defaultBlendFunc();
                drawFullScreenRect(mat, screenW, screenH,
                        0.6f + 0.4f * glareR, 0.6f + 0.4f * glareG, 0.6f + 0.4f * glareB, safeAlpha);
            }
        } else {
            // FULL POWER 厄介 BLINDING MODE!
            // Layer A: Full-screen searing whiteout wash (alpha-blended so even pitch-black areas turn blinding white!)
            float whiteoutAlpha = Math.min(0.84f, currentGlare * 0.58f);
            if (whiteoutAlpha > 0.005f) {
                RenderSystem.defaultBlendFunc();
                float wr = 0.72f + 0.28f * glareR;
                float wg = 0.72f + 0.28f * glareG;
                float wb = 0.72f + 0.28f * glareB;
                drawFullScreenRect(mat, screenW, screenH, wr, wg, wb, whiteoutAlpha);
            }

            // Layer B: Additive screen-space radial glare + screen-spanning horizontal anamorphic streak!
            RenderSystem.blendFuncSeparate(
                    GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

            if (hasProjectedSpot && spotStrength > 0.05f) {
                float cx = spotNormX * screenW;
                float cy = spotNormY * screenH;
                float maxDim = Math.max(screenW, screenH);

                // Huge neon outer radial halo
                drawScreenRadialDisc(mat, cx, cy, maxDim * (0.48f + 0.22f * spotStrength),
                        glareR, glareG, glareB, Math.min(0.85f, spotStrength * 0.55f));
                // Blinding pure #FFFFFF central flash disc
                drawScreenRadialDisc(mat, cx, cy, maxDim * (0.24f + 0.14f * spotStrength),
                        1.0f, 1.0f, 1.0f, Math.min(0.95f, spotStrength * 0.78f));

                // Screen-wide horizontal Anamorphic Lens Flare Bar across your entire monitor!
                float barW = screenW * (0.75f + 0.45f * spotStrength);
                float barH = screenH * (0.045f + 0.055f * spotStrength);
                drawScreenDiamond(mat, cx, cy, barW, barH, glareR, glareG, glareB, Math.min(0.80f, spotStrength * 0.65f));
                drawScreenDiamond(mat, cx, cy, barW * 0.75f, barH * 0.38f, 1.0f, 1.0f, 1.0f, Math.min(0.96f, spotStrength * 0.88f));

                // Vertical cross-star spike on screen!
                drawScreenDiamond(mat, cx, cy, screenW * 0.032f, screenH * (0.48f + 0.25f * spotStrength),
                        1.0f, 1.0f, 1.0f, Math.min(0.82f, spotStrength * 0.65f));
            }

            // Layer C: Lingering central retinal afterimage bloom (stays briefly even after you look away!)
            if (afterimageBurn > 0.008f) {
                float cx = screenW * 0.5f;
                float cy = screenH * 0.5f;
                float radius = Math.min(screenW, screenH) * (0.34f + 0.22f * afterimageBurn);
                drawScreenRadialDisc(mat, cx, cy, radius,
                        0.65f + 0.35f * afterR, 0.65f + 0.35f * afterG, 0.65f + 0.35f * afterB,
                        Math.min(0.45f, afterimageBurn * 0.95f));
            }
        }

        // Always restore clean GL state so vanilla HUD renders cleanly!
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    private static void drawFullScreenRect(Matrix4f mat, int w, int h, float r, float g, float b, float a) {
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buf.vertex(mat, 0, h, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, w, h, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, w, 0, 0).color(r, g, b, a).endVertex();
        buf.vertex(mat, 0, 0, 0).color(r, g, b, a).endVertex();
        BufferUploader.drawWithShader(buf.end());
    }

    private static void drawScreenRadialDisc(Matrix4f mat, float cx, float cy, float radius,
                                             float r, float g, float b, float centerAlpha) {
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        buf.vertex(mat, cx, cy, 0).color(r, g, b, centerAlpha).endVertex();
        int segs = 24;
        for (int i = 0; i <= segs; i++) {
            double ang = (2.0 * Math.PI * i) / segs;
            float x = cx + (float) Math.cos(ang) * radius;
            float y = cy + (float) Math.sin(ang) * radius;
            buf.vertex(mat, x, y, 0).color(r, g, b, 0.0f).endVertex();
        }
        BufferUploader.drawWithShader(buf.end());
    }

    private static void drawScreenDiamond(Matrix4f mat, float cx, float cy, float halfW, float halfH,
                                          float r, float g, float b, float alpha) {
        BufferBuilder buf = Tesselator.getInstance().getBuilder();
        buf.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buf.vertex(mat, cx - halfW, cy, 0).color(r, g, b, 0.0f).endVertex();
        buf.vertex(mat, cx, cy + halfH, 0).color(r, g, b, alpha).endVertex();
        buf.vertex(mat, cx + halfW, cy, 0).color(r, g, b, 0.0f).endVertex();
        buf.vertex(mat, cx, cy - halfH, 0).color(r, g, b, alpha).endVertex();
        BufferUploader.drawWithShader(buf.end());
    }

    private PeacockGlareOverlay() {}
}
