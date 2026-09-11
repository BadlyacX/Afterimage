package com.badlyac.afterimage.monster.palemimic;

import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PlayerPathRecorder {

    private final Map<UUID, Deque<PathPoint>> historyMap = new ConcurrentHashMap<>();
    private final Map<UUID, Boolean> lastGroundMap = new ConcurrentHashMap<>();
    private static final int MAX_SIZE = 200;

    public void record(ServerPlayer player) {
        UUID id = player.getUUID();

        Deque<PathPoint> history = historyMap.computeIfAbsent(
                id, k -> new ArrayDeque<>()
        );

        // Always record once per tick, even while the player is standing still
        // (e.g. only turning their head). MimicFollowGoal indexes this history
        // by tick offset (delayTicks), so skipping ticks here would desync the
        // replay delay from real time and drop rotation-only movement entirely.
        history.addLast(new PathPoint(
                player.position(),
                player.getDeltaMovement(),
                player.getYRot(),
                player.getYHeadRot(),
                player.getXRot(),
                isJumped(player),
                player.onGround(),
                player.isShiftKeyDown(),
                player.isSprinting(),
                player.isSwimming(),
                player.getPose()
        ));

        if (history.size() > MAX_SIZE) {
            history.removeFirst();
        }
    }

    public PathPoint getDelayed(UUID id, long delay) {
        Deque<PathPoint> history = historyMap.get(id);
        if (history == null || history.size() <= delay) return null;

        int targetIndex = (int) (history.size() - 1 - delay);
        int i = 0;
        for (PathPoint p : history) {
            if (i == targetIndex) return p;
            i++;
        }

        return null;
    }

    public boolean isJumped(ServerPlayer player) {
        UUID id = player.getUUID();
        boolean wasOnGround = lastGroundMap.getOrDefault(id, false);
        boolean onGround = player.onGround();

        boolean jumped = wasOnGround && !onGround && player.getDeltaMovement().y > 0;

        lastGroundMap.put(id, onGround);
        return jumped;
    }

    public void clear(UUID id) {
        historyMap.remove(id);
    }

}
