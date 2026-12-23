package com.wajumod.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.RenderType;

/**
 * Clean translucent POSITION_COLOR RenderType for subtle band reunion ground rings
 * and floating 2D CP speech bubble cards (depth-write OFF, smooth alpha blending).
 */
public final class PlushieSocialRenderTypes extends RenderType {

    private static final RenderType TRANSLUCENT_COLOR = RenderType.create(
            "wajumod_plushie_social_translucent",
            DefaultVertexFormat.POSITION_COLOR,
            VertexFormat.Mode.QUADS,
            512,
            false,
            true,
            RenderType.CompositeState.builder()
                    .setShaderState(POSITION_COLOR_SHADER)
                    .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                    .setCullState(NO_CULL)
                    .setWriteMaskState(COLOR_WRITE)
                    .createCompositeState(false)
    );

    public static RenderType translucentColor() {
        return TRANSLUCENT_COLOR;
    }

    private PlushieSocialRenderTypes(String name, VertexFormat format, VertexFormat.Mode mode,
                                     int bufferSize, boolean affectsCrumbling, boolean sortOnUpload,
                                     Runnable setupState, Runnable clearState) {
        super(name, format, mode, bufferSize, affectsCrumbling, sortOnUpload, setupState, clearState);
    }
}
