package com.badlyac.afterimage.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.AbstractPackResources;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.IoSupplier;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * A resource pack backed directly by a legacy Minecraft client jar already
 * sitting on this machine (see {@link LegacyTexturePackFinder}). It never
 * copies a single texture out of that jar into this mod - it just opens the
 * jar as a zip and streams individual PNGs back on demand, remapping today's
 * (post-1.13 "Flattening") texture paths to their pre-Flattening equivalents
 * via {@link LegacyTextureAliases}.
 * <p>
 * Only block and item textures are served. Anything else (models, blockstates,
 * lang, sounds - none of which are format-compatible with a decade-old jar)
 * and any block/item that either didn't exist yet back then or isn't in the
 * alias table is simply not found here, so the resource stack falls back to
 * whatever pack sits below this one (vanilla, or Programmer Art).
 */
public final class LegacyTexturePackResources extends AbstractPackResources {

    private static final String DESCRIPTION =
            "Real pre-Flattening block/item textures, read live from your own legacy client jar";

    private final File jarFile;
    private ZipFile zip;
    private boolean failedToOpen;
    private int hits = 0;
    private int misses = 0;

    public LegacyTexturePackResources(String id, File jarFile) {
        super(id, true);
        this.jarFile = jarFile;
    }

    private ZipFile zip() {
        if (failedToOpen) return null;
        if (zip == null) {
            try {
                zip = new ZipFile(jarFile);
            } catch (IOException e) {
                failedToOpen = true;
                return null;
            }
        }
        return zip;
    }

    @Override
    public IoSupplier<InputStream> getRootResource(String... elements) {
        if (elements.length != 1 || !"pack.mcmeta".equals(elements[0])) return null;

        byte[] bytes = ("{\"pack\":{\"pack_format\":15,\"description\":\"" + DESCRIPTION + "\"}}")
                .getBytes(StandardCharsets.UTF_8);
        return () -> new ByteArrayInputStream(bytes);
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.CLIENT_RESOURCES || !location.getNamespace().equals("minecraft")) {
            return null;
        }

        String legacyPath = toLegacyPath(location.getPath());
        if (legacyPath == null) return null;

        ZipFile zipFile = zip();
        if (zipFile == null) return null;

        ZipEntry entry = zipFile.getEntry("assets/minecraft/" + legacyPath);
        if (entry == null) {
            if (++misses <= 5) {
                System.out.println("[LegacyTexture] miss: " + location.getPath() + " -> " + legacyPath + " (not in legacy jar)");
            }
            return null;
        }
        if (++hits <= 5) {
            System.out.println("[LegacyTexture] hit: " + location.getPath() + " -> " + legacyPath);
        }
        return IoSupplier.create(zipFile, entry);
    }

    /**
     * Translates e.g. {@code textures/block/oak_planks.png} (and its
     * {@code .mcmeta} animation companion, if any) into the pre-Flattening
     * path {@code textures/blocks/planks_oak.png}. Returns null for anything
     * that isn't a block/item texture path.
     */
    private static String toLegacyPath(String newPath) {
        String suffix = "";
        String path = newPath;
        if (path.endsWith(".mcmeta")) {
            suffix = ".mcmeta";
            path = path.substring(0, path.length() - suffix.length());
        }
        if (!path.endsWith(".png")) return null;
        String stem = path.substring(0, path.length() - ".png".length());

        String legacy = translate(stem, "textures/block/", "textures/blocks/", LegacyTextureAliases.BLOCKS);
        if (legacy == null) {
            legacy = translate(stem, "textures/item/", "textures/items/", LegacyTextureAliases.ITEMS);
        }
        return legacy == null ? null : legacy + ".png" + suffix;
    }

    private static String translate(String stem, String newPrefix, String legacyPrefix, Map<String, String> aliases) {
        if (!stem.startsWith(newPrefix)) return null;
        String name = stem.substring(newPrefix.length());
        return legacyPrefix + aliases.getOrDefault(name, name);
    }

    @Override
    public void listResources(PackType type, String namespace, String path, PackResources.ResourceOutput output) {
        // Every name we can serve already exists (under its current-version
        // stem) in a lower-priority pack, so nothing new needs to be listed -
        // getResource() only ever overrides bytes for already-known names.
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? Set.of("minecraft") : Set.of();
    }

    @Override
    public void close() {
        if (zip != null) {
            try {
                zip.close();
            } catch (IOException ignored) {
            }
            zip = null;
        }
    }
}
