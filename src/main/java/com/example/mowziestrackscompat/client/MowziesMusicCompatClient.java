package com.example.mowziestrackscompat.client;

import com.example.mowziestrackscompat.MowziesTracksCompat;
import com.example.mowziestrackscompat.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

@Mod.EventBusSubscriber(modid = MowziesTracksCompat.MODID, value = Dist.CLIENT)
public class MowziesMusicCompatClient {

    // Boss entity IDs confirmed from Mowzie's Mobs 1.7.3 advancements JSON
    private static final ResourceLocation FROSTMAW_ID = new ResourceLocation("mowziesmobs", "frostmaw");
    private static final ResourceLocation WROUGHTNAUT_ID = new ResourceLocation("mowziesmobs", "ferrous_wroughtnaut");
    private static final ResourceLocation UMVUTHI_ID = new ResourceLocation("mowziesmobs", "umvuthi");

    // Boss theme SoundEvent IDs (from mowziesmobs sounds.json)
    private static final Set<ResourceLocation> MOWZIE_THEME_EVENTS = Set.of(
            new ResourceLocation("mowziesmobs", "music.ferrous_wroughtnaut_theme"),
            new ResourceLocation("mowziesmobs", "music.frostmaw_theme"),
            new ResourceLocation("mowziesmobs", "music.umvuthi_theme"),

            // Sculptor themes (optional but safe to mute too)
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_combat"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_ending"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_intro"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_level1_1"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_level1_2"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_level2_1"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_level2_2"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_level3_1"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_level3_2"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_outro"),
            new ResourceLocation("mowziesmobs", "music.sculptor_theme_transition")
    );

    // Underlying file paths used by those events (extra safety)
    private static final Set<ResourceLocation> MOWZIE_THEME_FILES = Set.of(
            new ResourceLocation("mowziesmobs", "music/ferrous_wroughtnaut"),
            new ResourceLocation("mowziesmobs", "music/frostmaw"),
            new ResourceLocation("mowziesmobs", "music/umvuthi"),
            new ResourceLocation("mowziesmobs", "music/sculptor/combat"),
            new ResourceLocation("mowziesmobs", "music/sculptor/ending"),
            new ResourceLocation("mowziesmobs", "music/sculptor/intro"),
            new ResourceLocation("mowziesmobs", "music/sculptor/level1_1"),
            new ResourceLocation("mowziesmobs", "music/sculptor/level1_2"),
            new ResourceLocation("mowziesmobs", "music/sculptor/level2_1"),
            new ResourceLocation("mowziesmobs", "music/sculptor/level2_2"),
            new ResourceLocation("mowziesmobs", "music/sculptor/level3_1"),
            new ResourceLocation("mowziesmobs", "music/sculptor/level3_2"),
            new ResourceLocation("mowziesmobs", "music/sculptor/outro"),
            new ResourceLocation("mowziesmobs", "music/sculptor/transition")
    );

    private static final double BOSS_RADIUS = 64.0D;

    private static int tick = 0;
    private static ResourceLocation currentBossId = null;
    private static BossMusicSound currentMusic = null;

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        SoundInstance inst = event.getSound();
        if (inst == null) return;

        ResourceLocation loc = inst.getLocation();
        if (loc == null) return;

        // Hard mute Mowzie boss themes
        if (MOWZIE_THEME_EVENTS.contains(loc) || MOWZIE_THEME_FILES.contains(loc)) {
            event.setSound(null);
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        tick++;
        if (tick % 10 != 0) return; // check 2x/sec

        ResourceLocation boss = findNearbyBoss(mc);
        if (boss == null) {
            stopBossMusic();
            return;
        }

        if (!boss.equals(currentBossId)) {
            startBossMusic(boss);
        }
    }

    private static ResourceLocation findNearbyBoss(Minecraft mc) {
        var level = mc.level;
        var player = mc.player;

        for (Entity e : level.getEntities(player, player.getBoundingBox().inflate(BOSS_RADIUS))) {
            if (!(e instanceof LivingEntity le)) continue;
            if (!le.isAlive()) continue;

            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(le.getType());
            if (id == null) continue;

            if (FROSTMAW_ID.equals(id) || WROUGHTNAUT_ID.equals(id) || UMVUTHI_ID.equals(id)) {
                return id;
            }
        }
        return null;
    }

    private static void startBossMusic(ResourceLocation bossId) {
        stopBossMusic();

        Minecraft mc = Minecraft.getInstance();

        // Stop whatever music is currently playing so boss music wins
        try { mc.getMusicManager().stopPlaying(); } catch (Throwable ignored) {}

        SoundEvent ev;
        if (FROSTMAW_ID.equals(bossId)) {
            ev = ModSounds.FROSTMAW_BOSS.get();
        } else if (WROUGHTNAUT_ID.equals(bossId)) {
            ev = ModSounds.FERROUS_WROUGHTNAUT_BOSS.get();
        } else if (UMVUTHI_ID.equals(bossId)) {
            ev = ModSounds.UMVUTHI_BOSS.get();
        } else {
            return;
        }

        currentBossId = bossId;
        currentMusic = new BossMusicSound(ev);
        mc.getSoundManager().play(currentMusic);
    }

    private static void stopBossMusic() {
        if (currentMusic != null) {
            try { currentMusic.stopNow(); } catch (Throwable ignored) {}
        }
        currentMusic = null;
        currentBossId = null;
    }

    private static class BossMusicSound extends AbstractTickableSoundInstance {
        protected BossMusicSound(SoundEvent event) {
            super(event, SoundSource.MUSIC, RandomSource.create());
            this.looping = true;
            this.delay = 0;
            this.volume = 1.0F;
            this.relative = true;
            this.x = 0;
            this.y = 0;
            this.z = 0;
        }

        @Override
        public void tick() {
            // stop handled by stopBossMusic()
        }

        public void stopNow() {
            this.stop();
        }
    }
}
