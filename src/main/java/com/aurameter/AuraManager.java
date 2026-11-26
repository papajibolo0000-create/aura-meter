package com.aurameter;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/** Server-side aura logic: triggers, storage, sync to client. */
public final class AuraManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Map<UUID, Long> DATA = new HashMap<>();
    private static final Map<UUID, Double> MAX_FALL = new HashMap<>();
    private static Path file;

    private AuraManager() {}

    public static void init() {
        ServerLifecycleEvents.SERVER_STARTED.register(AuraManager::load);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> save());
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.getPlayer(), 0, ""));
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> MAX_FALL.remove(handler.getPlayer().getUUID()));
        ServerTickEvents.END_SERVER_TICK.register(AuraManager::tick);

        // Low HP clutch + boss kills
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
            if (entity instanceof ServerPlayer dead) {
                MAX_FALL.remove(dead.getUUID());
                add(dead, -1000, "Wasted");
                return;
            }
            Entity killerE = source.getEntity();
            if (!(killerE instanceof ServerPlayer killer)) return;
            EntityType<?> type = entity.getType();
            if (type == EntityType.ENDER_DRAGON || type == EntityType.WITHER) {
                add(killer, 2500, "Boss Slain!");
            }
            if (type.getCategory() == MobCategory.MONSTER && killer.getHealth() < 6.0f) {
                add(killer, 1000, "Low HP Clutch!");
            }
        });

        // Clumsy fall + Creeper moment
        ServerLivingEntityEvents.AFTER_DAMAGE.register((LivingEntity entity, DamageSource source, float base, float taken, boolean blocked) -> {
            if (!(entity instanceof ServerPlayer p) || taken <= 0) return;
            if (source.is(DamageTypeTags.IS_FALL) && taken >= 4.0f) {
                add(p, -300, "Clumsy Fall");
            }
            Entity src = source.getEntity();
            if (src != null && src.getType() == EntityType.CREEPER && source.is(DamageTypeTags.IS_EXPLOSION)) {
                add(p, -500, "Creeper Moment");
            }
        });

        // Rare finds
        PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
            if (!(player instanceof ServerPlayer sp) || sp.isCreative()) return;
            Block b = state.getBlock();
            if (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE || b == Blocks.ANCIENT_DEBRIS) {
                add(sp, 500, "Rare Find!");
            }
        });
    }

    private static void tick(MinecraftServer server) {
        if (server.getTickCount() % 6000 == 0) save();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            UUID id = p.getUUID();
            if (!p.isAlive() || p.isCreative() || p.isSpectator() || p.isFallFlying()) {
                MAX_FALL.remove(id);
                continue;
            }
            double fd = p.fallDistance;
            Double tracked = MAX_FALL.get(id);
            if (fd > 0) {
                if (tracked == null || fd > tracked) MAX_FALL.put(id, fd);
            } else if (tracked != null) {
                boolean landed = p.onGround() || p.isInWater();
                if (landed && tracked >= 15.0) add(p, 750, "Insane Clutch!");
                MAX_FALL.remove(id);
            }
        }
    }

    // ---- API ----
    public static long get(ServerPlayer p) { return DATA.getOrDefault(p.getUUID(), 0L); }

    public static void add(ServerPlayer p, int delta, String reason) {
        long total = DATA.merge(p.getUUID(), (long) delta, Long::sum);
        sync(p, delta, reason);
    }

    public static void set(ServerPlayer p, long value, String reason) {
        long old = get(p);
        DATA.put(p.getUUID(), value);
        long diff = value - old;
        int delta = (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, diff));
        sync(p, delta, reason);
    }

    private static void sync(ServerPlayer p, int delta, String reason) {
        ServerPlayNetworking.send(p, new AuraPayload(get(p), delta, reason));
    }

    // ---- storage ----
    private static void load(MinecraftServer server) {
        DATA.clear();
        file = server.getWorldPath(LevelResource.ROOT).resolve("aurameter.json");
        if (!Files.exists(file)) return;
        try (Reader r = Files.newBufferedReader(file)) {
            Map<String, Long> m = GSON.fromJson(r, new TypeToken<Map<String, Long>>() {}.getType());
            if (m != null) m.forEach((k, v) -> DATA.put(UUID.fromString(k), v));
        } catch (Exception e) {
            System.err.println("[AuraMeter] Failed to load data: " + e);
        }
    }

    private static void save() {
        if (file == null) return;
        try (Writer w = Files.newBufferedWriter(file)) {
            Map<String, Long> m = new HashMap<>();
            DATA.forEach((k, v) -> m.put(k.toString(), v));
            GSON.toJson(m, w);
        } catch (Exception e) {
            System.err.println("[AuraMeter] Failed to save data: " + e);
        }
    }
}
