package com.badlyac.afterimage.dimension.nostalgia;

import com.badlyac.afterimage.AfterimageMod;
import com.badlyac.afterimage.registry.registries.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

@Mod.EventBusSubscriber(modid = AfterimageMod.MOD_ID)
public final class NostalgiaWorldSetup {

    private static final BlockPos SPAWN_XZ = new BlockPos(0, 0, 0);
    private static final int HOUSE_RADIUS = 10;
    private static final int FLATTEN_MARGIN = 4;
    private static final int FLATTEN_DEPTH = 4;
    private static final int TAPER_WIDTH = 6;
    private static final String MARKER_FILE_NAME = "nostalgia_house_placed.dat";

    @SubscribeEvent
    public static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getTo() != ModDimensions.NOSTALGIA_LEVEL) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        ServerLevel level = player.serverLevel();

        if (!isHousePlaced(level)) {
            System.out.println("[Nostalgia] onChangeDimension: player arrived, placing house near player");
            if (placeHouse(level, player.blockPosition())) {
                markHousePlaced(level);
            }
        }
    }

    private static Path getMarkerFile(ServerLevel level) {
        return level.getServer()
                .getWorldPath(LevelResource.ROOT)
                .resolve("afterimage")
                .resolve(MARKER_FILE_NAME);
    }

    private static boolean isHousePlaced(ServerLevel level) {
        return Files.exists(getMarkerFile(level));
    }

    private static void markHousePlaced(ServerLevel level) {
        Path markerFile = getMarkerFile(level);
        try {
            Files.createDirectories(markerFile.getParent());
            NbtIo.writeCompressed(new CompoundTag(), markerFile.toFile());
        } catch (IOException e) {
            System.err.println("[Nostalgia] Failed to persist house-placed marker: " + e.getMessage());
        }
    }

    public static void applyTo(ServerLevel level) {
        int surfaceY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, SPAWN_XZ.getX(), SPAWN_XZ.getZ());
        BlockPos spawnPos = new BlockPos(SPAWN_XZ.getX(), Math.max(surfaceY, level.getMinBuildHeight()), SPAWN_XZ.getZ());
        level.setDefaultSpawnPos(spawnPos, 0F);
        System.out.println("[Nostalgia] applyTo: set spawn to " + spawnPos);
    }

    private static boolean placeHouse(ServerLevel level, BlockPos nearPos) {
        System.out.println("[Nostalgia] placeHouse: nearPos=" + nearPos);

        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("afterimage", "nostalgic_house");
        Optional<StructureTemplate> opt = level.getStructureManager().get(id);
        System.out.println("[Nostalgia] template present: " + opt.isPresent());

        if (opt.isEmpty()) {
            System.err.println("[Nostalgia] FAILED: nostalgic_house.nbt not found via StructureTemplateManager");
            return false;
        }

        StructureTemplate template = opt.get();
        Vec3i size = template.getSize();
        System.out.println("[Nostalgia] template size: " + size.getX() + "x" + size.getY() + "x" + size.getZ());

        if (size.getX() == 0 || size.getY() == 0 || size.getZ() == 0) {
            System.err.println("[Nostalgia] FAILED: template has zero-size, .nbt may be empty");
            return false;
        }

        RandomSource random = RandomSource.create(level.getSeed());
        int offsetX = random.nextIntBetweenInclusive(-HOUSE_RADIUS, HOUSE_RADIUS);
        int offsetZ = random.nextIntBetweenInclusive(-HOUSE_RADIUS, HOUSE_RADIUS);
        int placeX = nearPos.getX() + offsetX;
        int placeZ = nearPos.getZ() + offsetZ;
        System.out.println("[Nostalgia] offset: (" + offsetX + ", " + offsetZ + "), target XZ: (" + placeX + ", " + placeZ + ")");

        level.getChunkAt(new BlockPos(placeX, 0, placeZ));

        int groundY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, placeX, placeZ);
        System.out.println("[Nostalgia] groundY: " + groundY + " (minBuild=" + level.getMinBuildHeight() + ")");

        if (groundY <= level.getMinBuildHeight()) {
            System.err.println("[Nostalgia] FAILED: groundY is at or below min build height, chunk may not be generated");
            return false;
        }

        BlockPos origin = new BlockPos(placeX, groundY, placeZ);

        flattenArea(level, placeX, placeZ, size, groundY, nearPos);

        System.out.println("[Nostalgia] placing structure at: " + origin);

        boolean success = template.placeInWorld(
                level, origin, origin, new StructurePlaceSettings(), level.random, 2);
        System.out.println("[Nostalgia] placeInWorld result: " + success);
        return success;
    }

    /**
     * 把結構腳印（含 margin）整片削平成單一高度 groundY，外圍再留一圈 TAPER_WIDTH，
     * 高度從 groundY 漸變回原本地形高度，做出緩坡而不是直接斷崖，看起來更自然。
     * avoidPos 周圍（玩家目前所在的那一柱）完全不補實心方塊，
     * 避免目標高度跟玩家實際站的高度沒對齊時把玩家直接埋進土裡。
     */
    private static void flattenArea(ServerLevel level, int placeX, int placeZ, Vec3i size, int groundY, BlockPos avoidPos) {
        int coreMinX = placeX - FLATTEN_MARGIN;
        int coreMaxX = placeX + size.getX() + FLATTEN_MARGIN;
        int coreMinZ = placeZ - FLATTEN_MARGIN;
        int coreMaxZ = placeZ + size.getZ() + FLATTEN_MARGIN;
        int coreClearTopY = groundY + size.getY() + FLATTEN_MARGIN;

        int outerMinX = coreMinX - TAPER_WIDTH;
        int outerMaxX = coreMaxX + TAPER_WIDTH;
        int outerMinZ = coreMinZ - TAPER_WIDTH;
        int outerMaxZ = coreMaxZ + TAPER_WIDTH;

        for (int x = outerMinX; x < outerMaxX; x++) {
            for (int z = outerMinZ; z < outerMaxZ; z++) {
                level.getChunkAt(new BlockPos(x, 0, z));

                boolean inCore = x >= coreMinX && x < coreMaxX && z >= coreMinZ && z < coreMaxZ;

                int targetY;
                int clearTopY;
                if (inCore) {
                    targetY = groundY;
                    clearTopY = coreClearTopY;
                } else {
                    double distOutsideCore = distanceOutsideCore(x, z, coreMinX, coreMaxX, coreMinZ, coreMaxZ);
                    double t = Mth.clamp(distOutsideCore / TAPER_WIDTH, 0.0, 1.0);
                    int originalY = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z);
                    targetY = Math.round(Mth.lerp((float) t, groundY, originalY));
                    clearTopY = targetY + FLATTEN_DEPTH;
                }

                for (int y = targetY + 1; y <= clearTopY; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!level.getBlockState(pos).isAir()) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
                    }
                }

                boolean isPlayerColumn = Math.abs(x - avoidPos.getX()) <= 1 && Math.abs(z - avoidPos.getZ()) <= 1;
                if (isPlayerColumn) continue;

                for (int y = targetY; y > targetY - FLATTEN_DEPTH && y > level.getMinBuildHeight(); y--) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (level.getBlockState(pos).isAir()) {
                        boolean isSurface = y == targetY;
                        level.setBlock(pos, isSurface ? Blocks.GRASS_BLOCK.defaultBlockState() : Blocks.DIRT.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static double distanceOutsideCore(int x, int z, int coreMinX, int coreMaxX, int coreMinZ, int coreMaxZ) {
        int dx = Math.max(Math.max(coreMinX - x, x - (coreMaxX - 1)), 0);
        int dz = Math.max(Math.max(coreMinZ - z, z - (coreMaxZ - 1)), 0);
        return Math.sqrt((double) dx * dx + (double) dz * dz);
    }
}
