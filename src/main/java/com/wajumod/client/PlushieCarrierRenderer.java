package com.wajumod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wajumod.WajuMod;
import com.wajumod.block.HorizontalDecorBlock;
import com.wajumod.block.entity.PlushieCarrierBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders the plushie stored snugly inside the transparent PVC plushie carrier bag!
 * Also squishes and bounces to the beat when "朋友的酒 DJ" is playing nearby!
 */
public class PlushieCarrierRenderer implements BlockEntityRenderer<PlushieCarrierBlockEntity> {
    private static final Map<String, ResourceLocation> TEXTURE_CACHE = new ConcurrentHashMap<>();

    public PlushieCarrierRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(PlushieCarrierBlockEntity be, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!be.hasPlushie()) return;

        String plushieId = be.getStoredPlushieId();
        ResourceLocation texture = TEXTURE_CACHE.computeIfAbsent(plushieId,
                id -> new ResourceLocation(WajuMod.MOD_ID, "textures/entity/plushie/" + id + ".png"));

        BlockState state = be.getBlockState();
        Direction facing = state.hasProperty(HorizontalDecorBlock.FACING)
                ? state.getValue(HorizontalDecorBlock.FACING)
                : Direction.NORTH;

        BlockPos pos = be.getBlockPos();
        float sx = 1.0f;
        float sy = 1.0f;
        SpeakerSoundManager.DanceTransform dance =
                SpeakerSoundManager.getPengyouDanceTransform(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        if (dance != null) {
            // Slightly gentler inside the carrier pouch so it stays neatly inside the clear PVC walls!
            sx = 1.0f + (dance.scaleX() - 1.0f) * 0.55f;
            sy = 1.0f + (dance.scaleY() - 1.0f) * 0.65f;
        }

        poseStack.pushPose();
        poseStack.translate(0.5, 0.08, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

        float size = 0.43f;
        float halfW = (size * 0.5f) * sx;
        float height = size * sy;

        VertexConsumer vc = bufferSource.getBuffer(RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose pose = poseStack.last();
        Matrix4f poseMat = pose.pose();
        Matrix3f normalMat = pose.normal();

        vertex(vc, poseMat, normalMat, -halfW, 0.0f,   0.0f, 0.0f, 1.0f, packedLight);
        vertex(vc, poseMat, normalMat,  halfW, 0.0f,   0.0f, 1.0f, 1.0f, packedLight);
        vertex(vc, poseMat, normalMat,  halfW, height, 0.0f, 1.0f, 0.0f, packedLight);
        vertex(vc, poseMat, normalMat, -halfW, height, 0.0f, 0.0f, 0.0f, packedLight);

        poseStack.popPose();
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
