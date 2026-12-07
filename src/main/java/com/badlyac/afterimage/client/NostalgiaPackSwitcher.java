package com.badlyac.afterimage.client;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.Collection;

public final class NostalgiaPackSwitcher {

    private static final String PROGRAMMER_ART_ID = "programmer_art";

    private static boolean active = false;
    private static boolean playerHadPackEnabled = false;
    private static String appliedPackId = null;

    public static void sync(boolean inNostalgia) {
        if (inNostalgia == active) return;
        active = inNostalgia;

        Minecraft mc = Minecraft.getInstance();
        PackRepository repo = mc.getResourcePackRepository();
        Collection<String> selected = new ArrayList<>(repo.getSelectedIds());

        if (inNostalgia) {
            // Prefer the real legacy textures when this machine actually has a
            // legacy client jar (see LegacyTexturePackFinder); otherwise fall
            // back to vanilla's Programmer Art like before.
            appliedPackId = repo.isAvailable(LegacyTexturePackFinder.PACK_ID)
                    ? LegacyTexturePackFinder.PACK_ID
                    : PROGRAMMER_ART_ID;
            System.out.println("[LegacyTexture] entering Nostalgia, applying pack: " + appliedPackId
                    + " (legacy available=" + repo.isAvailable(LegacyTexturePackFinder.PACK_ID) + ")");

            playerHadPackEnabled = selected.contains(appliedPackId);
            if (!playerHadPackEnabled) {
                selected.add(appliedPackId);
                repo.setSelected(selected);
                mc.reloadResourcePacks();
            }
        } else {
            if (appliedPackId != null && !playerHadPackEnabled && selected.contains(appliedPackId)) {
                selected.remove(appliedPackId);
                repo.setSelected(selected);
                mc.reloadResourcePacks();
            }
            appliedPackId = null;
        }
    }
}
