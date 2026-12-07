package com.badlyac.afterimage.dimension.nostalgia;

import com.badlyac.afterimage.AfterimageMod;
import com.badlyac.afterimage.registry.registries.ModDimensions;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Blocks every way of setting a respawn point inside Nostalgia. Sleeping in a
 * bed, charging/using a respawn anchor, and the /spawnpoint command all end up
 * calling ServerPlayer#setRespawnPosition, which fires this single cancelable
 * event - cancelling it here covers all three without hooking each one
 * separately (and without stopping the bed/anchor from otherwise working, e.g.
 * still letting a bed skip the night).
 */
@Mod.EventBusSubscriber(modid = AfterimageMod.MOD_ID)
public final class NostalgiaSpawnPointBlocker {

    @SubscribeEvent
    public static void onSetSpawn(PlayerSetSpawnEvent event) {
        if (event.getSpawnLevel() != ModDimensions.NOSTALGIA_LEVEL) return;

        event.setCanceled(true);

        if (event.getEntity() instanceof ServerPlayer player) {
            player.displayClientMessage(
                    Component.literal("You can't set a respawn point here")
                            .withStyle(ChatFormatting.RED),
                    true
            );
        }
    }
}
