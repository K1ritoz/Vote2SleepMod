package com.github.k1ritoz.vote2sleep.mc;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.sounds.SoundEvent;
//? if >=1.21.11 {
/*import net.minecraft.resources.Identifier;*/
//?} else {
import net.minecraft.resources.ResourceLocation;
//?}
//? if >=1.19.3 {
import net.minecraft.core.registries.BuiltInRegistries;
//?} else {
/*import net.minecraft.core.Registry;*/
//?}

import java.util.Locale;
import java.util.Map;

public final class SoundAndParticleBridge {
    private static final Map<String, String> PARTICLE_ALIASES = Map.of(
            "ENCHANT", "minecraft:enchant",
            "ENCHANTMENT_TABLE", "minecraft:enchant",
            "HAPPY_VILLAGER", "minecraft:happy_villager",
            "END_ROD", "minecraft:end_rod",
            "FIREWORK", "minecraft:firework",
            "FIREWORKS_SPARK", "minecraft:firework",
            "HEART", "minecraft:heart",
            "CRIT", "minecraft:crit",
            "PORTAL", "minecraft:portal"
    );

    private SoundAndParticleBridge() {
    }

    public static String normalizeKey(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String trimmed = raw.trim();
        String alias = PARTICLE_ALIASES.get(trimmed.toUpperCase(Locale.ROOT));
        if (alias != null) {
            return alias;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        if (!lower.contains(":")) {
            lower = "minecraft:" + lower.replace('_', '.');
        }
        return lower;
    }

    public static String normalizeParticleKey(String raw, String fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String trimmed = raw.trim();
        String alias = PARTICLE_ALIASES.get(trimmed.toUpperCase(Locale.ROOT));
        if (alias != null) {
            return alias;
        }
        String lower = trimmed.toLowerCase(Locale.ROOT);
        return lower.contains(":") ? lower : "minecraft:" + lower;
    }

    public static SoundEvent resolveSound(String rawSound) {
        String key = normalizeKey(rawSound, "minecraft:entity.experience_orb.pickup");
        //? if >=1.21.11 {
        /*Identifier id = Identifier.tryParse(key);
        if (id == null) {
            id = Identifier.tryParse("minecraft:entity.experience_orb.pickup");
        }
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getOptional(id).orElse(null);
        return event != null ? event : SoundEvent.createVariableRangeEvent(id);*/
        //?} else if >=1.21.2 {
        /*ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) {
            id = ResourceLocation.tryParse("minecraft:entity.experience_orb.pickup");
        }
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getOptional(id).orElse(null);
        return event != null ? event : SoundEvent.createVariableRangeEvent(id);*/
        //?} else if >=1.19.3 {
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) {
            id = ResourceLocation.tryParse("minecraft:entity.experience_orb.pickup");
        }
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getOptional(id).orElse(null);
        return event != null ? event : SoundEvent.createVariableRangeEvent(id);
        //?} else {
        /*ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) {
            id = ResourceLocation.tryParse("minecraft:entity.experience_orb.pickup");
        }
        SoundEvent event = Registry.SOUND_EVENT.getOptional(id).orElse(null);
        return event != null ? event : new SoundEvent(id);*/
        //?}
    }

    public static ParticleOptions resolveParticle(String rawParticle) {
        String key = normalizeParticleKey(rawParticle, "minecraft:enchant");
        //? if >=1.21.11 {
        /*Identifier id = Identifier.tryParse(key);
        if (id == null) {
            return null;
        }
        ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getOptional(id).orElse(null);*/
        //?} else if >=1.19.3 {
        ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) {
            return null;
        }
        ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.getOptional(id).orElse(null);
        //?} else {
        /*ResourceLocation id = ResourceLocation.tryParse(key);
        if (id == null) {
            return null;
        }
        ParticleType<?> type = Registry.PARTICLE_TYPE.getOptional(id).orElse(null);*/
        //?}
        if (type instanceof ParticleOptions options) {
            return options;
        }
        return null;
    }
}
