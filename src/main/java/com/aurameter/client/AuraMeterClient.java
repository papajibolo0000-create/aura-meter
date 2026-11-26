package com.aurameter.client;

import com.aurameter.AuraMeter;
import com.aurameter.AuraPayload;
import com.aurameter.AuraTier;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;

public class AuraMeterClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        AuraConfig.load();

        ClientPlayNetworking.registerGlobalReceiver(AuraPayload.TYPE, (payload, context) -> AuraHud.onUpdate(payload));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> AuraHud.reset());

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT,
                Identifier.fromNamespaceAndPath(AuraMeter.MOD_ID, "hud"), AuraHud::render);

        ClientTickEvents.END_CLIENT_TICK.register(this::particles);
    }

    private void particles(Minecraft mc) {
        if (!AuraConfig.particles || mc.level == null || mc.player == null || mc.isPaused()) return;
        AuraTier t = AuraTier.of(AuraHud.total());
        if (t != AuraTier.MAIN && t != AuraTier.GOAT) return;
        int period = t == AuraTier.GOAT ? 2 : 4;
        if (mc.player.tickCount % period != 0) return;

        RandomSource r = mc.player.getRandom();
        double ang = r.nextDouble() * Math.PI * 2;
        double rad = 0.6 + r.nextDouble() * 0.4;
        double x = mc.player.getX() + Math.cos(ang) * rad;
        double y = mc.player.getY() + r.nextDouble() * 1.8;
        double z = mc.player.getZ() + Math.sin(ang) * rad;
        ParticleOptions type = t == AuraTier.GOAT ? ParticleTypes.WAX_ON : ParticleTypes.ELECTRIC_SPARK;
        mc.level.addParticle(type, x, y, z, 0, 0.03, 0);
    }
}
