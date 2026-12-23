package com.wajumod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * Custom full-bright & multi-layer Additive Blending RenderTypes for the overexposed Peacock Light!
 * - SOLID_FULLBRIGHT: pure #FFFFFF incandescent rod cores completely unaffected by darkness.
 * - ADDITIVE_BLOOM: true additive blending (SRC_ALPHA, ONE) with depth-write OFF so 4+ stacked
 *   high-saturation glow halos, lens flare streaks, and cross starbursts sum straight into nuclear white-out!
 */
public final class PeacockGlowRenderTypes extends RenderType {

    private static final RenderType SOLID_FULLBRIGHT = RenderType.create(
            "wajumod_peacock_core_fullbright",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            256,
            false,
            false,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(NO_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_DEPTH_WRITE)
                    .createCompositeState(false)
    );

    private static final RenderType ADDITIVE_BLOOM = RenderType.create(
            "wajumod_peacock_additive_bloom",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            2048,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(ADDITIVE_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );

    public static RenderType solidFullBright() {
        return SOLID_FULLBRIGHT;
    }

    public static RenderType additiveBloom() {
        return ADDITIVE_BLOOM;
    }

    private PeacockGlowRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode,
                                   int bufferSize, boolean affectsCrumbling, boolean sortOnUpload,
                                   Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }
}
