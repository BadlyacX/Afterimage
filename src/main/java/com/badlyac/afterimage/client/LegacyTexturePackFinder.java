package com.badlyac.afterimage.client;

import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.repository.RepositorySource;
import net.minecraftforge.event.AddPackFindersEvent;

import java.io.File;
import java.util.function.Consumer;

/**
 * Makes {@link #PACK_ID} available as a selectable resource pack, but only
 * when a legacy Minecraft client jar can actually be found on this machine
 * (the vanilla launcher's own version cache, or an explicit override). On any
 * machine without that jar - including anyone else who installs this mod -
 * this quietly registers nothing, and {@link NostalgiaPackSwitcher} falls back
 * to vanilla's Programmer Art. Either way, no Mojang asset ever ships inside
 * this mod: this class only ever reads a jar the player already legally owns.
 */
public final class LegacyTexturePackFinder implements RepositorySource {

    public static final String PACK_ID = "afterimage_legacy_1_8";

    // 1.8 and 1.8.9 use identical block/item textures; 1.8.9 is the one
    // actually cached by the vanilla launcher's version list.
    private static final String LEGACY_VERSION = "1.8.9";

    public static void addPackFinder(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) return;
        event.addRepositorySource(new LegacyTexturePackFinder());
    }

    @Override
    public void loadPacks(Consumer<Pack> onLoad) {
        File jar = findLegacyJar();
        if (jar == null) {
            System.out.println("[LegacyTexture] no legacy client jar found, skipping pack registration");
            return;
        }
        System.out.println("[LegacyTexture] found legacy client jar: " + jar);

        Pack pack = Pack.readMetaAndCreate(
                PACK_ID,
                Component.literal("Legacy (" + LEGACY_VERSION + ") Textures"),
                false,
                id -> new LegacyTexturePackResources(id, jar),
                PackType.CLIENT_RESOURCES,
                Pack.Position.TOP,
                PackSource.BUILT_IN
        );

        System.out.println("[LegacyTexture] readMetaAndCreate returned: " + pack);

        if (pack != null) {
            onLoad.accept(pack);
        }
    }

    private static File findLegacyJar() {
        String override = System.getProperty("afterimage.legacyTextureJar");
        if (override != null) {
            File f = new File(override);
            if (f.isFile()) return f;
        }

        for (String dotMinecraft : candidateDotMinecraftDirs()) {
            if (dotMinecraft == null) continue;
            File jar = new File(dotMinecraft, "versions/" + LEGACY_VERSION + "/" + LEGACY_VERSION + ".jar");
            if (jar.isFile()) return jar;
        }
        return null;
    }

    private static String[] candidateDotMinecraftDirs() {
        String appData = System.getenv("APPDATA");
        String home = System.getProperty("user.home");
        return new String[]{
                appData != null ? appData + "/.minecraft" : null,
                home != null ? home + "/.minecraft" : null,
                home != null ? home + "/Library/Application Support/minecraft" : null
        };
    }
}
