package com.galang.incursion;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.List;

public class IncursionClient implements ClientModInitializer {
    private int ticks = -1;
    private BlockPos origin = BlockPos.ORIGIN;
    private Planet planet;
    private int seed;
    private List<float[]> meteors = List.of();
    private SoundInstance music;

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(Sync.ID, (p, ctx) -> {
            ticks = p.ticks();
            origin = p.origin();
            if (seed != p.seed() || meteors.isEmpty()) {
                seed = p.seed();
                meteors = Timeline.meteors(seed);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (ticks >= 0 && !mc.isPaused()) ticks++;
            if (ticks > Timeline.END * 20) ticks = -1;

            // lagu mengikuti adegan
            if (ticks >= 0 && music == null) {
                music = PositionedSoundInstance.master(SoundEvent.of(Identifier.of("incursion", "theme")), 1f, 1f);
                mc.getSoundManager().play(music);
            } else if (ticks < 0 && music != null) {
                mc.getSoundManager().stop(music);
                music = null;
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> ticks = -1);

        WorldRenderEvents.AFTER_ENTITIES.register(ctx -> {
            if (ticks < 0) return;
            if (planet == null) planet = new Planet(1234L);
            float t = (ticks + ctx.tickCounter().getTickDelta(true)) / 20f;
            Vec3d rel = Vec3d.of(origin).subtract(ctx.camera().getPos());

            RenderSystem.setShader(GameRenderer::getPositionColorProgram);
            RenderSystem.enableDepthTest();
            RenderSystem.disableCull();
            Effects.portal(rel, t);
            if (t > Timeline.EMERGE) planet.render(rel, t);
            Effects.meteors(rel, t, ctx.world(), origin, meteors);
            RenderSystem.enableCull();
        });
    }
}
