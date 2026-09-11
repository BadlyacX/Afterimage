package com.badlyac.afterimage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.MusicManager;
import net.minecraft.sounds.Music;

/**
 * Forces the dimension's music to start the instant a player enters Nostalgia,
 * instead of waiting for the biome's normal (~5-10 min) random start delay.
 */
public final class NostalgiaMusicTrigger {

    private static boolean active = false;

    public static void sync(boolean inNostalgia) {
        if (inNostalgia == active) return;
        active = inNostalgia;

        if (!inNostalgia) return;

        Minecraft mc = Minecraft.getInstance();
        MusicManager musicManager = mc.getMusicManager();

        // Whatever vanilla would naturally pick for the current situation - the
        // nostalgia biome's music.sound, unless something takes priority (a
        // screen's own music, creative flight, etc.), same as the normal system.
        Music music = mc.getSituationalMusic();
        if (music != null && !musicManager.isPlayingMusic(music)) {
            musicManager.startPlaying(music);
        }
    }
}
