package com.wajumod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wajumod.WajuMod;
import com.wajumod.entity.PlushieEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class PlushieEntityRenderer extends EntityRenderer<PlushieEntity> {
    private static final Map<String, ResourceLocation> TEXTURE_CACHE = new ConcurrentHashMap<>();
    private static final float BASE_VISUAL_SIZE = 0.62f;

    public PlushieEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.22f;
        this.shadowStrength = 0.45f;
    }

    @Override
    public ResourceLocation getTextureLocation(PlushieEntity entity) {
        return TEXTURE_CACHE.computeIfAbsent(entity.getPlushieId(),
                id -> new ResourceLocation(WajuMod.MOD_ID, "textures/entity/plushie/" + id + ".png"));
    }

    @Override
    public void render(PlushieEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float scale = entity.getPlushieScale();
        this.shadowRadius = Math.min(1.6f, 0.20f * scale);

        PlushieSocialManager.EntityVisualState social = PlushieSocialManager.getVisualState(entity.getId());
        float smoothTime = (entity.tickCount % 100000) + partialTick;

        // 0. Subtle soft translucent Band Reunion ground aura ring under feet (never blocks photos!)
        if (social != null && social.auraAlpha > 0.01f) {
            renderBandAuraRing(poseStack, bufferSource, scale, social.bandColor, social.auraAlpha, smoothTime);
        }

        poseStack.pushPose();

        float stretchX = 1.0f;
        float stretchY = 1.0f;
        float totalHopY = 0.0f;
        float swayDeg = 0.0f;

        // 1. Synchronized Q彈 130 BPM beat dance when a nearby speaker plays "朋友的酒 DJ"!
        SpeakerSoundManager.DanceTransform dance =
                SpeakerSoundManager.getPengyouDanceTransform(entity.getX(), entity.getY(), entity.getZ());
        if (dance != null) {
            stretchX *= dance.scaleX();
            stretchY *= dance.scaleY();
            totalHopY += dance.hopY() * scale;
            this.shadowRadius = Math.min(2.0f, 0.20f * scale * dance.scaleX());
        }

        // 2. Cute squishy bounce when patted
        int bounceTicks = entity.getBounceTicks();
        if (bounceTicks > 0) {
            float t = (10.0f - bounceTicks + partialTick) / 10.0f;
            t = Math.max(0.0f, Math.min(1.0f, t));
            totalHopY += (float) Math.sin(t * Math.PI) * 0.14f * scale;
            float patY = 1.0f + (float) Math.sin(t * Math.PI * 2.0) * 0.10f;
            stretchY *= patY;
            stretchX *= 1.0f / (float) Math.sqrt(patY);
        }

        // 3. Happy synchronized hop when full band reunites!
        if (social != null && social.reunionHopTicks > 0) {
            float t = (14.0f - social.reunionHopTicks + partialTick) / 14.0f;
            t = Math.max(0.0f, Math.min(1.0f, t));
            totalHopY += (float) Math.sin(t * Math.PI) * 0.17f * scale;
            float hopY = 1.0f + (float) Math.sin(t * Math.PI * 2.0) * 0.08f;
            stretchY *= hopY;
            stretchX *= 1.0f / (float) Math.sqrt(hopY);
        }

        // 4. Gentle synchronized sway when in an active CP pairing (softly damped if Q彈 dancing)
        if (social != null && social.cpSwayWeight > 0.01f) {
            float danceDamp = (dance != null) ? 0.35f : 1.0f;
            swayDeg = (float) Math.sin(smoothTime * 0.13f + social.cpPhaseOffset) * 3.8f * social.cpSwayWeight * danceDamp;
        }

        if (totalHopY != 0.0f) {
            poseStack.translate(0.0, totalHopY, 0.0);
        }

        // Cylindrical Y-axis billboard (always faces the player horizontally while staying upright!)
        if (entity.isBillboard()) {
            float camYaw = this.entityRenderDispatcher.camera.getYRot();
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - camYaw));
        } else {
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getYRot()));
        }

        if (swayDeg != 0.0f) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(swayDeg));
        }

        float size = BASE_VISUAL_SIZE * scale;
        float halfW = (size * 0.5f) * stretchX;
        float height = size * stretchY;

        ResourceLocation texture = getTextureLocation(entity);
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f poseMat = pose.pose();
        Matrix3f normalMat = pose.normal();

        // Quad from y=0 (flush on ground/mat/MRT seat/cinema seat) to y=height
        vertex(consumer, poseMat, normalMat, -halfW, 0.0f,   0.0f, 0.0f, 1.0f, packedLight);
        vertex(consumer, poseMat, normalMat,  halfW, 0.0f,   0.0f, 1.0f, 1.0f, packedLight);
        vertex(consumer, poseMat, normalMat,  halfW, height, 0.0f, 1.0f, 0.0f, packedLight);
        vertex(consumer, poseMat, normalMat, -halfW, height, 0.0f, 0.0f, 0.0f, packedLight);

        poseStack.popPose();

        // 5. Floating translucent 2D speech bubble above paired doll's head (fades smoothly in/out!)
        if (social != null && social.bubbleText != null && social.bubbleTicksRemaining > 0) {
            renderSpeechBubble(poseStack, bufferSource, social, scale, totalHopY, partialTick);
        }

        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    /**
     * Draws a soft, subtle, translucent band-color ground aura ring beneath reunited band dolls.
     * Kept gentle (~25-36% opacity) so it adds festive atmosphere without ever obscuring group photos!
     */
    private static void renderBandAuraRing(PoseStack poseStack, MultiBufferSource bufferSource,
                                           float scale, int rgb, float auraAlpha, float smoothTime) {
        float r = ((rgb >> 16) & 0xFF) / 255.0f;
        float g = ((rgb >> 8) & 0xFF) / 255.0f;
        float b = (rgb & 0xFF) / 255.0f;
        float pulse = 0.88f + 0.12f * (float) Math.sin(smoothTime * 0.12f);

        float outerR = 0.34f * scale * (0.96f + 0.04f * pulse);
        float ringInner = outerR * 0.72f;
        float ringOuter = outerR * 1.04f;

        VertexConsumer vc = bufferSource.getBuffer(PlushieSocialRenderTypes.translucentColor());
        poseStack.pushPose();
        poseStack.translate(0.0, 0.014, 0.0);
        Matrix4f mat = poseStack.last().pose();

        int segs = 20;
        float discAlpha = 0.18f * auraAlpha * pulse;
        float ringAlpha = 0.36f * auraAlpha * pulse;

        for (int i = 0; i < segs; i++) {
            double a1 = (2.0 * Math.PI * i) / segs;
            double a2 = (2.0 * Math.PI * (i + 1)) / segs;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);

            // Soft radial pastel fill fading to 0 at edge
            vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, discAlpha).endVertex();
            vc.vertex(mat, 0.0f, 0.0f, 0.0f).color(r, g, b, discAlpha).endVertex();
            vc.vertex(mat, c2 * outerR, 0.0f, s2 * outerR).color(r, g, b, 0.0f).endVertex();
            vc.vertex(mat, c1 * outerR, 0.0f, s1 * outerR).color(r, g, b, 0.0f).endVertex();

            // Delicate outer halo ring (tinted gently toward white for soft glow)
            float rr = r * 0.65f + 0.35f;
            float rg = g * 0.65f + 0.35f;
            float rb = b * 0.65f + 0.35f;
            vc.vertex(mat, c1 * ringInner, 0.002f, s1 * ringInner).color(rr, rg, rb, 0.0f).endVertex();
            vc.vertex(mat, c2 * ringInner, 0.002f, s2 * ringInner).color(rr, rg, rb, 0.0f).endVertex();
            vc.vertex(mat, c2 * ringOuter, 0.002f, s2 * ringOuter).color(rr, rg, rb, ringAlpha).endVertex();
            vc.vertex(mat, c1 * ringOuter, 0.002f, s1 * ringOuter).color(rr, rg, rb, ringAlpha).endVertex();
        }
        poseStack.popPose();
    }

    /**
     * Renders a crisp, cute, translucent 2D floating speech bubble above the doll's head
     * with smooth fade-in (0.3s) and fade-out (0.6s) so it never blocks group screenshots!
     */
    private void renderSpeechBubble(PoseStack poseStack, MultiBufferSource bufferSource,
                                    PlushieSocialManager.EntityVisualState social,
                                    float scale, float totalHopY, float partialTick) {
        String text = social.bubbleText;
        if (text == null || text.isEmpty()) return;

        float rem = social.bubbleTicksRemaining - partialTick;
        float elapsed = social.bubbleTotalTicks - rem;
        if (rem <= 0.0f) return;

        // Smooth fade-in (6 ticks) & smooth fade-out (12 ticks)
        float fadeIn = Math.min(1.0f, Math.max(0.0f, elapsed / 6.0f));
        float fadeOut = Math.min(1.0f, Math.max(0.0f, rem / 12.0f));
        float fade = Math.min(fadeIn, fadeOut);
        if (fade < 0.04f) return;

        // Gentle upward float as the bubble fades in/out
        float floatRise = (1.0f - fadeOut) * 0.09f - (1.0f - fadeIn) * 0.06f;

        Font font = this.getFont();
        int textW = font.width(text);
        float textScale = 0.0125f * Math.max(0.85f, Math.min(1.45f, (float) Math.sqrt(scale)));

        poseStack.pushPose();
        poseStack.translate(0.0, BASE_VISUAL_SIZE * scale + totalHopY + 0.20 * scale + floatRise, 0.0);
        // Face camera fully cleanly (2D floating speech bubble!)
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(-textScale, -textScale, textScale);

        Matrix4f mat = poseStack.last().pose();
        VertexConsumer vc = bufferSource.getBuffer(PlushieSocialRenderTypes.translucentColor());

        float padX = 5.5f;
        float padTop = 3.5f;
        float padBot = 3.5f;
        float x0 = -textW * 0.5f - padX;
        float x1 =  textW * 0.5f + padX;
        float y0 = -padTop;
        float y1 = 8.5f + padBot;

        // Soft translucent dark-navy card background (readable over bright daytime sky & dark rooms alike!)
        float bgA = 0.66f * fade;
        drawRect(vc, mat, x0, y0, x1, y1, 0.02f, 0.10f, 0.12f, 0.18f, bgA);

        // Cute pastel accent border in pairing's color (top + bottom thin trim!)
        float ar = ((social.bubbleAccentColor >> 16) & 0xFF) / 255.0f;
        float ag = ((social.bubbleAccentColor >> 8) & 0xFF) / 255.0f;
        float ab = (social.bubbleAccentColor & 0xFF) / 255.0f;
        float borderA = 0.82f * fade;
        drawRect(vc, mat, x0, y0 - 1.2f, x1, y0, 0.018f, ar, ag, ab, borderA);
        drawRect(vc, mat, x0, y1, x1, y1 + 1.0f, 0.018f, ar, ag, ab, borderA * 0.75f);

        // Tiny speech-bubble pointer tail pointing down toward the doll's head
        float tailW = 3.2f;
        float tailH = 4.0f;
        vc.vertex(mat, -tailW, y1 + 1.0f, 0.02f).color(0.10f, 0.12f, 0.18f, bgA).endVertex();
        vc.vertex(mat,  0.0f,  y1 + 1.0f + tailH, 0.02f).color(0.10f, 0.12f, 0.18f, bgA).endVertex();
        vc.vertex(mat,  0.0f,  y1 + 1.0f + tailH, 0.02f).color(0.10f, 0.12f, 0.18f, bgA).endVertex();
        vc.vertex(mat,  tailW, y1 + 1.0f, 0.02f).color(0.10f, 0.12f, 0.18f, bgA).endVertex();

        // Crisp fading text (guard alphaByte >= 8 because Minecraft Font treats alpha < 4 as opaque 255!)
        int alphaByte = Math.min(255, Math.round(fade * 255.0f));
        if (alphaByte >= 8) {
            int textColor = (alphaByte << 24) | 0xFFF8FC;
            font.drawInBatch(text, -textW * 0.5f, 0.5f, textColor, false, mat, bufferSource,
                    Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        }

        poseStack.popPose();
    }

    private static void drawRect(VertexConsumer vc, Matrix4f mat, float x0, float y0, float x1, float y1, float z,
                                 float r, float g, float b, float a) {
        vc.vertex(mat, x0, y1, z).color(r, g, b, a).endVertex();
        vc.vertex(mat, x1, y1, z).color(r, g, b, a).endVertex();
        vc.vertex(mat, x1, y0, z).color(r, g, b, a).endVertex();
        vc.vertex(mat, x0, y0, z).color(r, g, b, a).endVertex();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f poseMat, Matrix3f normalMat,
                               float x, float y, float z, float u, float v, int packedLight) {
        consumer.vertex(poseMat, x, y, z)
                .color(255, 255, 255, 255)
                .uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(packedLight)
                .normal(normalMat, 0.0f, 1.0f, 0.0f)
                .endVertex();
    }
}
