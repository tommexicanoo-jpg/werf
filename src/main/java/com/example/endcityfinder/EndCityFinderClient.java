package com.example.endcityfinder;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientChunkEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EndCityFinderClient implements ClientModInitializer {
    private static final int SCAN_DELAY_TICKS = 10;   // espera a que el chunk termine de cargar
    private static final int TRAIL_INTERVAL = 8;      // cada cuantos ticks se redibuja el rastro
    private static final double ARRIVE_DISTANCE = 6.0; // al llegar aqui se quita el objetivo

    public static KeyMapping toggleKey;
    public static KeyMapping menuKey;

    private static final Map<ChunkPos, Integer> pending = new HashMap<>();
    private static final Set<ChunkPos> alerted = new HashSet<>();
    private static final List<BlockPos> targets = new ArrayList<>();
    private static int tick = 0;

    @Override
    public void onInitializeClient() {
        FinderConfig.load();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.endcityfinder.toggle", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_K, KeyMapping.Category.MISC));
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.endcityfinder.menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, KeyMapping.Category.MISC));

        ClientChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            if (!FinderConfig.get().enabled || level.dimension() != Level.END) return;
            pending.put(chunk.getPos(), tick + SCAN_DELAY_TICKS);
        });
        ClientChunkEvents.CHUNK_UNLOAD.register((level, chunk) -> pending.remove(chunk.getPos()));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> reset());

        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);
    }

    public static void reset() {
        pending.clear();
        alerted.clear();
        targets.clear();
    }

    private void onTick(Minecraft mc) {
        tick++;

        while (toggleKey.consumeClick()) {
            FinderConfig cfg = FinderConfig.get();
            cfg.enabled = !cfg.enabled;
            FinderConfig.save();
            if (mc.player != null) {
                mc.gui.getChat().addMessage(Component.literal("[EndCityFinder] " + (cfg.enabled ? "ACTIVADO" : "DESACTIVADO"))
                        .withStyle(cfg.enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
            }
        }
        while (menuKey.consumeClick()) {
            mc.setScreen(new FinderConfigScreen(mc.screen));
        }

        ClientLevel level = mc.level;
        if (level == null || mc.player == null) return;

        FinderConfig cfg = FinderConfig.get();
        if (!cfg.enabled || level.dimension() != Level.END) return;

        // Escanear chunks pendientes
        Iterator<Map.Entry<ChunkPos, Integer>> it = pending.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<ChunkPos, Integer> e = it.next();
            if (tick < e.getValue()) continue;
            it.remove();
            ChunkPos cp = e.getKey();
            if (alerted.contains(cp)) continue;

            LevelChunk chunk = level.getChunkSource().getChunkNow(cp.x(), cp.z());
            if (chunk == null) continue;

            int count = 0;
            BlockPos best = null;
            double bestDist = Double.MAX_VALUE;
            for (BlockEntity be : chunk.getBlockEntities().values()) {
                if (be instanceof ChestBlockEntity) {
                    count++;
                    double d = be.getBlockPos().distSqr(mc.player.blockPosition());
                    if (d < bestDist) {
                        bestDist = d;
                        best = be.getBlockPos();
                    }
                }
            }
            if (count >= cfg.minChests && best != null) {
                alerted.add(cp);
                targets.add(best);
                alert(mc, count, best, cp);
            }
        }

        // Rastro de particulas hacia el cofre mas cercano
        if (cfg.trail && !targets.isEmpty() && tick % TRAIL_INTERVAL == 0) {
            drawTrail(mc, level);
        }
    }

    private void alert(Minecraft mc, int count, BlockPos pos, ChunkPos cp) {
        mc.gui.getChat().addMessage(Component.literal(
                        "[EndCityFinder] " + count + (count == 1 ? " cofre" : " cofres")
                                + " en chunk " + cp.x() + ", " + cp.z()
                                + " -> " + pos.getX() + " " + pos.getY() + " " + pos.getZ())
                .withStyle(ChatFormatting.LIGHT_PURPLE));

        float vol = FinderConfig.get().volume / 100.0f;
        if (vol > 0f) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_BELL.value(), 1.4f, vol));
        }
    }

    private void drawTrail(Minecraft mc, ClientLevel level) {
        BlockPos playerPos = mc.player.blockPosition();

        // quitar objetivos a los que ya llegaste
        targets.removeIf(t -> t.distSqr(playerPos) < ARRIVE_DISTANCE * ARRIVE_DISTANCE);
        if (targets.isEmpty()) return;

        BlockPos nearest = targets.get(0);
        for (BlockPos t : targets) {
            if (t.distSqr(playerPos) < nearest.distSqr(playerPos)) nearest = t;
        }

        Vec3 from = mc.player.getEyePosition().add(0, -0.6, 0);
        Vec3 to = Vec3.atCenterOf(nearest);
        Vec3 diff = to.subtract(from);
        double dist = diff.length();
        Vec3 dir = diff.normalize();

        double maxLen = Math.min(dist, 48.0);
        for (double d = 2.0; d < maxLen; d += 1.5) {
            Vec3 p = from.add(dir.scale(d));
            level.addParticle(ParticleTypes.END_ROD, p.x, p.y, p.z, 0, 0, 0);
        }
    }
}
