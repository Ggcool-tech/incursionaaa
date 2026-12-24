package com.galang.incursion;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.render.*;
import org.joml.Matrix4f;

final class Draw {
    static BufferBuilder begin() {
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    static void end(BufferBuilder buf) {
        BuiltBuffer built = buf.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
    }

    static void blend(boolean additive) {
        RenderSystem.enableBlend();
        RenderSystem.depthMask(false);
        if (additive) RenderSystem.blendFunc(GlStateManager.SrcFactor.SRC_ALPHA, GlStateManager.DstFactor.ONE);
        else RenderSystem.defaultBlendFunc();
    }

    static void solid() {
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
    }

    static void quad(BufferBuilder buf, Matrix4f m, float[] p, int color, float shade, int alpha) {
        int r = (int) ((color >> 16 & 255) * shade), g = (int) ((color >> 8 & 255) * shade), b = (int) ((color & 255) * shade);
        for (int i = 0; i < 12; i += 3) buf.vertex(m, p[i], p[i + 1], p[i + 2]).color(r, g, b, alpha);
    }

    static void cube(BufferBuilder buf, Matrix4f m, float s, int color, int alpha) {
        float[][] q = {
            {s,-s,-s, s,s,-s, s,s,s, s,-s,s}, {-s,-s,-s, -s,-s,s, -s,s,s, -s,s,-s},
            {-s,s,-s, -s,s,s, s,s,s, s,s,-s}, {-s,-s,-s, s,-s,-s, s,-s,s, -s,-s,s},
            {-s,-s,s, s,-s,s, s,s,s, -s,s,s}, {-s,-s,-s, -s,s,-s, s,s,-s, s,-s,-s}
        };
        float[] shade = {.7f, .7f, 1, .5f, .85f, .85f};
        for (int i = 0; i < 6; i++) quad(buf, m, q[i], color, shade[i], alpha);
    }
}
