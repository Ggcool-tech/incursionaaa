package com.galang.incursion;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.Heightmap;
import org.joml.Matrix4f;

import java.util.List;
import java.util.Random;

final class Effects {
    private static final float TAU = (float) (Math.PI * 2);

    static void portal(Vec3d rel, float t) {
        if (t > Timeline.APPROACH + 3) return;
        Matrix4f m = new Matrix4f().translation((float) rel.x, (float) rel.y + Timeline.PORTAL_Y, (float) rel.z + Timeline.PORTAL_Z);
        float open = Timeline.smooth(Timeline.OPEN, Timeline.EMERGE, t);
        float close = Timeline.smooth(Timeline.COLLAPSE, Timeline.APPROACH, t);
        float shake = 1 + close * .08f * MathHelper.sin(t * 31);
        float radius = 210 * open * (1 - close) * shake;

        if (radius > 1) {                       // lubang gelap berlapis, memberi kesan dalam
            Draw.blend(false);
            BufferBuilder d = Draw.begin();
            int[] tones = {0x2A0A5E, 0x1B0845, 0x10052E, 0x080218, 0x02000A};
            for (int i = 0; i < tones.length; i++)
                ring(d, m, 0, radius * (1 - i * .18f), -i * 7 - 2, t * (i + 1) * .15f, tones[i], 235, 235);
            Draw.end(d);
        }

        Draw.blend(true);
        BufferBuilder g = Draw.begin();
        if (radius > 1) {
            ring(g, m, radius * .97f, radius * 1.03f, 0, t, 0xC9B8FF, 255, 200);     // tepi menyala
            ring(g, m, radius * 1.03f, radius * 1.3f, 0, t, 0x6A2CFF, 150, 0);
            ring(g, m, radius * .7f, radius * .97f, -1, -t, 0x1E5BFF, 0, 140);
            for (int arm = 0; arm < 7; arm++)                                        // pusaran energi
                for (int i = 0; i < 24; i++) {
                    float k = i / 24f, k2 = (i + 1) / 24f;
                    float a1 = arm * TAU / 7 + k * 4 - t * .9f, a2 = arm * TAU / 7 + k2 * 4 - t * .9f;
                    line(g, m, MathHelper.cos(a1) * radius * k, MathHelper.sin(a1) * radius * k,
                               MathHelper.cos(a2) * radius * k2, MathHelper.sin(a2) * radius * k2,
                               1 + 5 * k, arm % 2 == 0 ? 0x8A3CFF : 0x2F8BFF, (int) (170 * k));
                }
        }
        // retakan langit
        float grow = Timeline.smooth(0, Timeline.EMERGE, t) * (1 - close);
        Random r = new Random(77);
        for (int c = 0; c < 22; c++) {
            float a = r.nextFloat() * TAU, x = MathHelper.cos(a) * 20, y = MathHelper.sin(a) * 20;
            for (int s = 0; s < 12; s++) {
                float bend = a + (r.nextFloat() - .5f) * 1.6f;
                float nx = x + MathHelper.cos(bend) * 27, ny = y + MathHelper.sin(bend) * 27;
                if (s < grow * 12) {
                    line(g, m, x, y, nx, ny, 3.5f * (1 - s / 13f), 0x7A45FF, 120);
                    line(g, m, x, y, nx, ny, 1.2f * (1 - s / 13f), 0xE8F4FF, 255);
                }
                x = nx;
                y = ny;
            }
        }
        // partikel tersedot ke portal
        for (int i = 0; i < 260 && t < Timeline.APPROACH; i++) {
            float life = (r.nextFloat() + t * (.05f + r.nextFloat() * .1f)) % 1;
            float a = r.nextFloat() * TAU + life * 3, d = (1 - life) * 320 + 10, s = .6f + r.nextFloat() * 1.8f;
            float x = MathHelper.cos(a) * d, y = MathHelper.sin(a) * d;
            line(g, m, x - s, y, x + s, y, s, i % 3 == 0 ? 0xFFFFFF : 0x9C6BFF, (int) (255 * grow * life));
        }
        // denyut terakhir
        float pulse = (t - Timeline.APPROACH + 1) / 4;
        if (pulse > 0 && pulse < 1) ring(g, m, pulse * 420, pulse * 420 + 45, 1, 0, 0xD8C8FF, (int) (255 * (1 - pulse)), 0);
        Draw.end(g);
        Draw.solid();
    }

    private static void ring(BufferBuilder buf, Matrix4f m, float in, float out, float z, float t, int color, int ai, int ao) {
        int r = color >> 16 & 255, g = color >> 8 & 255, b = color & 255, n = 72;
        for (int i = 0; i < n; i++) {
            float a1 = i * TAU / n, a2 = (i + 1) * TAU / n;
            float w1 = 1 + .07f * MathHelper.sin(a1 * 7 + t * 3) + .04f * MathHelper.sin(a1 * 13 - t * 5);
            float w2 = 1 + .07f * MathHelper.sin(a2 * 7 + t * 3) + .04f * MathHelper.sin(a2 * 13 - t * 5);
            buf.vertex(m, MathHelper.cos(a1) * in * w1, MathHelper.sin(a1) * in * w1, z).color(r, g, b, ai);
            buf.vertex(m, MathHelper.cos(a1) * out * w1, MathHelper.sin(a1) * out * w1, z).color(r, g, b, ao);
            buf.vertex(m, MathHelper.cos(a2) * out * w2, MathHelper.sin(a2) * out * w2, z).color(r, g, b, ao);
            buf.vertex(m, MathHelper.cos(a2) * in * w2, MathHelper.sin(a2) * in * w2, z).color(r, g, b, ai);
        }
    }

    private static void line(BufferBuilder buf, Matrix4f m, float x1, float y1, float x2, float y2, float w, int color, int alpha) {
        float dx = x2 - x1, dy = y2 - y1, len = MathHelper.sqrt(dx * dx + dy * dy) + .001f;
        float px = -dy / len * w, py = dx / len * w;
        Draw.quad(buf, m, new float[]{x1 + px, y1 + py, 2, x1 - px, y1 - py, 2, x2 - px, y2 - py, 2, x2 + px, y2 + py, 2}, color, 1, alpha);
    }

    static void meteors(Vec3d rel, float t, ClientWorld world, BlockPos o, List<float[]> list) {
        Matrix4f m = new Matrix4f();
        for (int i = 0; i < list.size(); i++) {
            float[] d = list.get(i);
            float k = (t - (d[2] - 6)) / 6;
            if (k <= 0 || k >= 1) continue;
            int ground = world.getTopY(Heightmap.Type.MOTION_BLOCKING, o.getX() + (int) d[0], o.getZ() + (int) d[1]) - o.getY();
            float[] from = Timeline.earth(d[2] - 6);
            float bottom = from[1] - Timeline.HALF * Timeline.scale(d[2] - 6);
            for (int tail = 6; tail >= 0; tail--) {
                float q = Math.max(0, k - tail * .025f);
                m.translation((float) rel.x + MathHelper.lerp(q, d[0] * .5f, d[0]),
                              (float) rel.y + MathHelper.lerp(q * q, bottom, ground),
                              (float) rel.z + MathHelper.lerp(q, from[2], d[1])).rotateXYZ(t * 2 + i, t * 3, i)
                 .scale(d[3] / 5);
                if (tail > 0) Draw.blend(true);
                BufferBuilder buf = Draw.begin();
                Draw.cube(buf, m, 4 - tail * .45f, tail == 0 ? 0x6B3A22 : 0xFF7A18, tail == 0 ? 255 : 160 - tail * 22);
                Draw.end(buf);
                if (tail > 0) Draw.solid();
            }
        }
    }
}
