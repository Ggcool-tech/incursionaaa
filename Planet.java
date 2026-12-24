package com.galang.incursion;

import net.minecraft.client.render.BufferBuilder;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.galang.incursion.Timeline.*;

/** Satu Bumi kubus. Tiap sisi 48x48 kolom, dibagi jadi bongkahan yang bisa pecah. */
final class Planet {
    private static final int N = 48, CHUNK = 8;
    private static final float CELL = 2, R = HALF, DEPTH = 6;

    private record Face(float[] p, Vector3f mid, Vector3f normal, int color, float shade) {}
    private static final class Piece {
        final List<Face> faces = new ArrayList<>();
        Vector3f center, axis;
        float speed, delay;
    }

    private final List<Piece> pieces = new ArrayList<>();
    private final long seed;

    Planet(long seed) {
        this.seed = seed;
        Random rnd = new Random(seed);
        int[][] dirs = {{1,0,0, 0,0,1, 0,1,0}, {-1,0,0, 0,1,0, 0,0,1}, {0,1,0, 1,0,0, 0,0,1},
                        {0,-1,0, 0,0,1, 1,0,0}, {0,0,1, 0,1,0, 1,0,0}, {0,0,-1, 1,0,0, 0,1,0}};
        for (int[] d : dirs) {
            Vector3f[] f = {new Vector3f(d[0], d[1], d[2]), new Vector3f(d[3], d[4], d[5]), new Vector3f(d[6], d[7], d[8])};
            for (int cu = 0; cu < N; cu += CHUNK)
                for (int cv = 0; cv < N; cv += CHUNK) build(f, cu, cv, rnd);
        }
    }

    private static Vector3f at(Vector3f[] f, float a, float b, float h) {
        return new Vector3f(f[0]).mul(R + h).add(new Vector3f(f[1]).mul(a)).add(new Vector3f(f[2]).mul(b));
    }

    private void build(Vector3f[] f, int cu, int cv, Random rnd) {
        Piece piece = new Piece();
        float half = CHUNK * CELL / 2;
        piece.center = at(f, cu * CELL - R + half, cv * CELL - R + half, 0);
        piece.axis = new Vector3f(rnd.nextFloat() - .5f, rnd.nextFloat() - .5f, rnd.nextFloat() - .5f).normalize();
        piece.speed = 2 + rnd.nextFloat() * 7;
        piece.delay = (piece.center.y + R) / (2 * R) * 8 + rnd.nextFloat() * 4;   // acak, bawah dulu
        for (int i = cu; i < cu + CHUNK; i++)
            for (int j = cv; j < cv + CHUNK; j++) {
                float a = i * CELL - R, b = j * CELL - R;
                Vector3f p = at(f, a + 1, b + 1, 0);
                float land = fbm(p.x / 30, p.y / 30, p.z / 30), dry = fbm(p.x / 40 + 31, p.y / 40, p.z / 40);
                float h = 0;
                int color = land < .40f ? 0x14327A : 0x2766C9;
                if (land >= .50f) {
                    h = .5f + Math.round((land - .5f) * 30);
                    color = land < .52f ? 0xE3D49A : h > 6 ? 0xF4F8FB : h > 4 ? 0x80807F : dry > .58f ? 0xD6B76A
                          : rnd.nextBoolean() ? 0x57A03A : 0x509636;
                }
                boolean edge = i == cu || j == cv || i == cu + CHUNK - 1 || j == cv + CHUNK - 1;
                box(piece, f, a, b, a + CELL, b + CELL, edge ? -DEPTH : 0, h, color, h > 0 || edge);
                boolean grass = color == 0x57A03A || color == 0x509636;
                float r = rnd.nextFloat();
                if (grass && dry < .47f && r < .4f) {                    // hutan
                    box(piece, f, a + .3f, b + .3f, a + 1.7f, b + 1.7f, h, h + 1.6f, 0x2C6B24, true);
                } else if (grass && r > .996f) {                         // kastil
                    box(piece, f, a - 1, b - 1, a + 3, b + 3, h, h + 1.5f, 0x8C8C8C, true);
                    for (int k = 0; k < 4; k++) {
                        float ta = a - 1.5f + (k % 2) * 4, tb = b - 1.5f + (k / 2) * 4;
                        box(piece, f, ta, tb, ta + 1, tb + 1, h, h + 4, 0xA8A8A8, true);
                    }
                } else if (grass && r > .92f) {                          // desa
                    box(piece, f, a + .4f, b + .4f, a + 1.6f, b + 1.6f, h, h + .8f, 0xB58A57, true);
                    box(piece, f, a + .2f, b + .2f, a + 1.8f, b + 1.8f, h + .8f, h + 1.3f, 0x9A3D2C, true);
                }
                if (fbm(p.x / 14 + 90, p.y / 14, p.z / 14) > .68f)       // awan
                    box(piece, f, a, b, a + CELL, b + CELL, 10, 10.5f, 0xFFFFFF, false);
            }
        pieces.add(piece);
    }

    private void box(Piece piece, Vector3f[] f, float a0, float b0, float a1, float b1, float h0, float h1, int color, boolean sides) {
        Vector3f[] c = new Vector3f[8];
        for (int k = 0; k < 8; k++)
            c[k] = at(f, (k & 1) == 0 ? a0 : a1, (k & 2) == 0 ? b0 : b1, (k & 4) == 0 ? h0 : h1);
        int[][] quads = {{4,5,7,6}, {0,1,5,4}, {2,3,7,6}, {0,2,6,4}, {1,3,7,5}};
        Vector3f[] normals = {f[0], new Vector3f(f[2]).negate(), f[2], new Vector3f(f[1]).negate(), f[1]};
        float[] shade = {1, .72f, .72f, .58f, .58f};
        float sun = .72f + .28f * Math.max(0, f[0].dot(.4f, .8f, .45f));
        for (int q = 0; q < (sides ? 5 : 1); q++) {
            float[] p = new float[12];
            Vector3f mid = new Vector3f();
            for (int k = 0; k < 4; k++) {
                Vector3f s = c[quads[q][k]];
                p[k * 3] = s.x; p[k * 3 + 1] = s.y; p[k * 3 + 2] = s.z;
                mid.add(s);
            }
            piece.faces.add(new Face(p, mid.mul(.25f), normals[q], color, shade[q] * sun));
        }
    }

    void render(Vec3d rel, float t) {
        float[] c = earth(t);
        float x = (float) rel.x + c[0], y = (float) rel.y + c[1], z = (float) rel.z + c[2];
        float scale = scale(t), spin = .55f + Math.min(t, IMPACT) * .006f;
        boolean emerging = t < COLLAPSE;

        Matrix4f m = new Matrix4f();
        Vector3f pos = new Vector3f(), dir = new Vector3f();
        BufferBuilder buf = Draw.begin();
        for (Piece p : pieces) {
            m.translation(x, y, z).scale(scale).rotateY(spin);
            float dt = t - IMPACT - p.delay;
            if (dt > 0) {
                Vector3f push = new Vector3f(p.center).normalize().mul(p.speed * dt);
                push.y = Math.abs(push.y);
                m.translate(push).translate(p.center).rotate(dt * .15f, p.axis).translate(-p.center.x, -p.center.y, -p.center.z);
            }
            for (Face f : p.faces) {
                m.transformPosition(f.mid, pos);                        // relatif ke kamera
                if (m.transformDirection(f.normal, dir).dot(pos) > 0) continue;   // lewati sisi belakang
                if (emerging && pos.z - (float) rel.z < PORTAL_Z) continue;       // masih di dalam portal
                Draw.quad(buf, m, f.p, f.color, f.shade, 255);
            }
        }
        m.translation(x, y, z).scale(scale).rotateY(spin);
        float core = (R - DEPTH - 1) * (1 - smooth(IMPACT, IMPACT + 20, t));
        if (!emerging && core > 0) Draw.cube(buf, m, core, 0xFF6A00, 255);
        Draw.end(buf);

        if (!emerging && t < IMPACT) {                                  // atmosfer
            float heat = smooth(100, IMPACT, t);
            Draw.blend(true);
            BufferBuilder air = Draw.begin();
            Draw.cube(air, m, R + 9, 0x3C9CFF, 18 + (int) (20 * heat));
            Draw.cube(air, m, R + 13, heat > .5f ? 0xFF6A30 : 0x3C9CFF, 10 + (int) (14 * heat));
            Draw.end(air);
            Draw.solid();
        }
    }

    private float hash(int x, int y, int z) {
        long h = seed + x * 341873128712L + y * 132897987541L + z * 42317861L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    private float noise(float x, float y, float z) {
        int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
        float fx = x - ix, fy = y - iy, fz = z - iz, sum = 0;
        for (int k = 0; k < 8; k++) {
            int dx = k & 1, dy = k >> 1 & 1, dz = k >> 2;
            sum += hash(ix + dx, iy + dy, iz + dz) * (dx == 1 ? fx : 1 - fx) * (dy == 1 ? fy : 1 - fy) * (dz == 1 ? fz : 1 - fz);
        }
        return sum;
    }

    private float fbm(float x, float y, float z) {
        return noise(x, y, z) * .65f + noise(x * 3, y * 3, z * 3) * .35f;
    }
}
