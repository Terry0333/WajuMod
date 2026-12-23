package com.wajumod.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.wajumod.WajuMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Renders 2D Billboard BanG Dream! plushies perched snugly on a player's Left & Right shoulders!
 * - Visible in Third-Person (F5) and to all other players in Multiplayer!
 * - Automatically hidden in First-Person view so it NEVER blocks crosshair or vision!
 * - Gently bobs while walking/running and sways/dances to nearby WajuMod Bluetooth Speakers!
 */
public class ShoulderPlushieLayer extends RenderLayer<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> {

    // =========================================================================
    // Easy-to-Tune Shoulder Placement & Size Constants (方便微調的縮放與偏移常數)
    // =========================================================================
    /** 肩上娃娃大小（格高，預設 0.44 格，Q 萌剛好坐在肩膀上不遮頭） */
    public static final float SHOULDER_SCALE = 0.44f;
    /** 左右偏移距離（距離身體中心線；左肩 +X，右肩 -X） */
    public static final float SHOULDER_OFFSET_X = 0.39f;
    /** 上下微調偏移（PlayerModel 空間：負數往上抬、正數往下壓；0.0 為肩膀正上方） */
    public static final float SHOULDER_OFFSET_Y = 0.02f;
    /** 前後微調偏移（正數往背後、負數往胸前） */
    public static final float SHOULDER_OFFSET_Z = 0.00f;

    private static final Map<String, ResourceLocation> TEXTURE_CACHE = new ConcurrentHashMap<>();

    public ShoulderPlushieLayer(RenderLayerParent<AbstractClientPlayer, PlayerModel<AbstractClientPlayer>> renderer) {
        super(renderer);
    }

    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                       AbstractClientPlayer player, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (player.isInvisible()) return;

        // First-Person View Guard: NEVER render local player's shoulder plushies in first-person
        // (even if first-person body mods are installed) so vision & crosshair stay 100% clear!
        Minecraft mc = Minecraft.getInstance();
        if (player == mc.player && mc.options.getCameraType().isFirstPerson()) {
            return;
        }

        ShoulderPlushieClientState.ShoulderPair pair = ShoulderPlushieClientState.get(player.getId());
        if (pair == null || !pair.hasAny()) return;

        float bodyYaw = Mth.rotLerp(partialTick, player.yBodyRotO, player.yBodyRot);
        float camYaw = mc.gameRenderer.getMainCamera().getYRot();

        // Check nearby Live Speaker music for rhythm sway / Q彈 bounce!
        SpeakerSoundManager.DanceTransform pengyouDance =
                SpeakerSoundManager.getPengyouDanceTransform(player.getX(), player.getY() + 1.4, player.getZ());
        boolean anyMusicPlaying = (pengyouDance != null)
                || SpeakerSoundManager.isAnySpeakerPlayingNear(player.getX(), player.getY() + 1.4, player.getZ());

        if (!pair.leftId().isEmpty()) {
            renderShoulderDoll(poseStack, bufferSource, packedLight, player,
                    pair.leftId(), true, limbSwing, limbSwingAmount, ageInTicks,
                    bodyYaw, camYaw, pengyouDance, anyMusicPlaying);
        }
        if (!pair.rightId().isEmpty()) {
            renderShoulderDoll(poseStack, bufferSource, packedLight, player,
                    pair.rightId(), false, limbSwing, limbSwingAmount, ageInTicks,
                    bodyYaw, camYaw, pengyouDance, anyMusicPlaying);
        }
    }

    private void renderShoulderDoll(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                                    AbstractClientPlayer player, String plushieId, boolean isLeft,
                                    float limbSwing, float limbSwingAmount, float ageInTicks,
                                    float bodyYaw, float camYaw,
                                    SpeakerSoundManager.DanceTransform pengyouDance, boolean anyMusicPlaying) {
        poseStack.pushPose();

        // 1. Move to player's Left (+X) or Right (-X) shoulder in PlayerModel space (Y=0 is shoulder top, +Y is down!)
        float xPos = isLeft ? SHOULDER_OFFSET_X : -SHOULDER_OFFSET_X;
        float crouchY = player.isCrouching() ? 0.20f : 0.0f;
        float yPos = crouchY + SHOULDER_OFFSET_Y;
        poseStack.translate(xPos, yPos, SHOULDER_OFFSET_Z);

        // 2. Flip back to upright world Y-up space, then face camera cleanly as a 2D Billboard!
        poseStack.scale(-1.0f, -1.0f, 1.0f);
        poseStack.mulPose(Axis.YP.rotationDegrees(bodyYaw - camYaw));

        // 3. Cute walking/running bob + subtle idle breathing + Live Speaker rhythm sway!
        float sidePhase = isLeft ? 0.0f : 1.15f;
        float clampedWalk = Math.min(1.0f, limbSwingAmount);
        float walkBob = Math.abs((float) Math.sin(limbSwing * 0.6662f + sidePhase)) * clampedWalk * 0.058f;
        float walkTilt = (float) Math.sin(limbSwing * 0.6662f + sidePhase) * clampedWalk * 4.5f;
        float idleBob = (float) Math.sin(ageInTicks * 0.12f + sidePhase) * 0.008f;

        float sx = 1.0f;
        float sy = 1.0f;
        float hopY = walkBob + idleBob;
        float tiltDeg = walkTilt;

        if (pengyouDance != null) {
            // Cute scaled-down Q彈 beat bounce on shoulder when "朋友的酒 DJ" plays!
            sx = 1.0f + (pengyouDance.scaleX() - 1.0f) * 0.65f;
            sy = 1.0f + (pengyouDance.scaleY() - 1.0f) * 0.65f;
            hopY += pengyouDance.hopY() * 0.65f;
            tiltDeg += (float) Math.sin(ageInTicks * 0.45f + sidePhase) * 6.5f;
        } else if (anyMusicPlaying) {
            // Gentle happy rhythm sway & mini-hop when ANY of the 18 Live Speaker songs plays nearby!
            float beatWave = (float) Math.sin(ageInTicks * 0.34f + sidePhase);
            tiltDeg += beatWave * 7.5f;
            hopY += Math.abs(beatWave) * 0.026f;
        }

        if (hopY != 0.0f) {
            poseStack.translate(0.0, hopY, 0.0);
        }
        if (tiltDeg != 0.0f) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(tiltDeg));
        }

        // 4. Render crisp upright 2D Billboard quad perched right on the shoulder!
        float halfW = (SHOULDER_SCALE * 0.5f) * sx;
        float height = SHOULDER_SCALE * sy;

        ResourceLocation texture = TEXTURE_CACHE.computeIfAbsent(plushieId,
                id -> new ResourceLocation(WajuMod.MOD_ID, "textures/entity/plushie/" + id + ".png"));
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
