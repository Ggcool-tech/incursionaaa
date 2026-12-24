package com.galang.incursion;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.util.ArrayDeque;
import java.util.List;

import static net.minecraft.server.command.CommandManager.literal;

public class Incursion implements ModInitializer {
    private ServerWorld world;
    private BlockPos origin;
    private int ticks, meteor, seed;
    private List<float[]> meteors;
    /** kolom yang menunggu dihancurkan: {x, z, kedalaman, tinggi} */
    private final ArrayDeque<int[]> columns = new ArrayDeque<>();

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(Sync.ID, Sync.CODEC);
        CommandRegistrationCallback.EVENT.register((d, access, env) -> d.register(literal("incursion")
            .requires(s -> s.hasPermissionLevel(2))
            .then(literal("start").executes(c -> {
                stop();
                world = c.getSource().getWorld();
                origin = BlockPos.ofFloored(c.getSource().getPosition());
                ticks = 0;
                meteor = 0;
                seed = world.random.nextInt();
                meteors = Timeline.meteors(seed);
                send();
                return 1;
            }))
            .then(literal("stop").executes(c -> { stop(); return 1; }))));
        ServerTickEvents.END_SERVER_TICK.register(server -> tick());
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> stop());
    }

    private void send() {
        for (ServerPlayerEntity p : world.getServer().getPlayerManager().getPlayerList()) {
            boolean here = p.getServerWorld() == world;
            ServerPlayNetworking.send(p, new Sync(here ? ticks : -1, origin, seed));
        }
    }

    private void stop() {
        if (world != null) {
            ticks = -1;
            send();
        }
        world = null;
        columns.clear();
    }

    private void tick() {
        if (world == null) return;
        ticks++;
        float t = ticks / 20f;
        if (ticks % 20 == 0) send();

        while (meteor < meteors.size() && t >= meteors.get(meteor)[2]) {
            float[] m = meteors.get(meteor++);
            crater(origin.getX() + (int) m[0], origin.getZ() + (int) m[1], (int) m[3]);
        }
        if (ticks == (int) (Timeline.IMPACT * 20))
            crater(origin.getX(), origin.getZ() - 120, 55);
        for (int n = 0; n < 90 && !columns.isEmpty(); n++) dig(columns.poll());
        if (t >= Timeline.END && columns.isEmpty()) stop();
    }

    private void crater(int cx, int cz, int r) {
        if (!world.isChunkLoaded(cx >> 4, cz >> 4)) return;
        int y = world.getTopY(Heightmap.Type.MOTION_BLOCKING, cx, cz);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                double k = 1 - (x * x + z * z) / (double) (r * r);
                if (k > 0) columns.add(new int[]{cx + x, cz + z, y - (int) (Math.sqrt(k) * Math.min(r, 20)), y + r});
            }
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER, cx, y + 1, cz, r > 10 ? 30 : 1, r / 2.0, 2, r / 2.0, 0);
        world.playSound(null, cx, y, cz, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, SoundCategory.BLOCKS, r > 10 ? 20 : 6, 0.6f);
    }

    private void dig(int[] c) {
        if (!world.isChunkLoaded(c[0] >> 4, c[1] >> 4)) return;
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int y = c[3]; y >= c[2]; y--) {
            p.set(c[0], y, c[1]);
            if (!world.getBlockState(p).isAir() && world.getBlockState(p).getHardness(world, p) >= 0)
                world.setBlockState(p, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS);
        }
        p.set(c[0], c[2] - 1, c[1]);
        if (world.random.nextInt(6) == 0 && world.getBlockState(p).getHardness(world, p) >= 0)
            world.setBlockState(p, Blocks.MAGMA_BLOCK.getDefaultState(), Block.NOTIFY_LISTENERS);
    }
}
