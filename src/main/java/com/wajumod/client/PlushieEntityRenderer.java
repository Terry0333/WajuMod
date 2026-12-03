package com.wajumod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wajumod.WajuMod;
import com.wajumod.entity.PlushieEntity;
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
        this.shadowRadius = 0.20f * scale;

        poseStack.pushPose();

        float stretchX = 1.0f;
        float stretchY = 1.0f;
        float totalHopY = 0.0f;

        // 1. Synchronized Q彈 130 BPM beat dance when a nearby speaker plays "朋友的酒 DJ"!
        SpeakerSoundManager.DanceTransform dance =
                SpeakerSoundManager.getPengyouDanceTransform(entity.getX(), entity.getY(), entity.getZ());
        if (dance != null) {
            stretchX *= dance.scaleX();
            stretchY *= dance.scaleY();
            totalHopY += dance.hopY() * scale;
            this.shadowRadius = 0.20f * scale * dance.scaleX();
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
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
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
