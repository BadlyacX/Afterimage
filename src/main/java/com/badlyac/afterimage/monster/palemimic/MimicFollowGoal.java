package com.badlyac.afterimage.monster.palemimic;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

public class MimicFollowGoal extends Goal {

    // Never let the replayed position land closer than this to the player it is
    // mimicking - once the player stops, the delayed history point eventually
    // converges on their exact live position, and without this the mimic would
    // walk right up and overlap them (an instant tell that it's "wrong").
    private static final double MIN_FOLLOW_DISTANCE = 2.0D;

    private final PaleMimicEntity mimic;
    private final PlayerPathRecorder recorder;

    private ServerPlayer target;
    private final long delayTicks;

    public MimicFollowGoal(
            PaleMimicEntity mimic,
            PlayerPathRecorder recorder,
            long delayTicks
    ) {
        this.mimic = mimic;
        this.recorder = recorder;
        this.delayTicks = delayTicks;

        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (mimic.isTriggered()) return false;

        target = mimic.getTargetPlayer();
        return target != null && !target.isRemoved();
    }

    @Override
    public boolean canContinueToUse() {
        return target != null && !target.isRemoved() && !mimic.isTriggered();
    }

    @Override
    public void stop() {
        target = null;
        mimic.getNavigation().stop();
        mimic.setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void tick() {
        if (target == null) return;

        PathPoint point = recorder.getDelayed(target.getUUID(), delayTicks);
        if (point == null) return;

        replay(point);
    }

    private void replay(PathPoint point) {
        mimic.getNavigation().stop();
        mimic.setDeltaMovement(point.movement());

        Vec3 desiredPos = point.pos();
        if (target != null && !target.isRemoved()) {
            desiredPos = keepAwayFromTarget(desiredPos, target.position());
        }

        // Intentionally NOT Entity#moveTo(...): it internally calls
        // setOldPosAndRot(), which stomps xo/yo/zo and yRotO/xRotO to match the
        // brand-new position/rotation every single tick. Vanilla relies on those
        // "previous tick" fields being genuinely stale for a whole tick to (a)
        // measure how far the mob actually moved (walk/limb-swing animation) and
        // (b) let Mob's BodyRotationControl detect movement at all - with them
        // wiped every tick it always thinks the mimic is standing still, fights
        // the rotation we set below, and the walk animation never plays. Plain
        // setPos/setYRot/setXRot leave those "old" fields alone, so the normal
        // per-tick bookkeeping in LivingEntity#tick() sees a real delta and both
        // systems behave the way they do for a real player.
        mimic.setPos(desiredPos.x, desiredPos.y, desiredPos.z);
        mimic.setYRot(point.yaw());
        mimic.setXRot(point.pitch());
        mimic.setYHeadRot(point.headYaw());
        mimic.setOnGround(point.onGround());
        // yBodyRot is left alone on purpose - Mob's BodyRotationControl now sees
        // genuine movement/head-rotation deltas and turns the body naturally,
        // the same way it would for any other mob (or a real player render).

        mimic.setShiftKeyDown(point.shiftKeyDown());
        mimic.setSprinting(point.sprinting());
        mimic.setSwimming(point.swimming());
        mimic.setPose(point.pose());

        if (point.jumping()) {
            mimic.getJumpControl().jump();
        }
    }

    /**
     * Pushes {@code desired} back along the line from {@code targetPos} so it
     * never lands closer than {@link #MIN_FOLLOW_DISTANCE} to the player being
     * mimicked. Used so a stationary (or just-stopped) player never gets the
     * mimic teleported directly on top of them.
     */
    private Vec3 keepAwayFromTarget(Vec3 desired, Vec3 targetPos) {
        double minDistSq = MIN_FOLLOW_DISTANCE * MIN_FOLLOW_DISTANCE;
        if (desired.distanceToSqr(targetPos) >= minDistSq) {
            return desired;
        }

        Vec3 direction = desired.subtract(targetPos);
        if (direction.lengthSqr() < 1.0E-4) {
            direction = mimic.position().subtract(targetPos);
        }
        if (direction.lengthSqr() < 1.0E-4) {
            direction = new Vec3(1.0, 0.0, 0.0);
        }

        return targetPos.add(direction.normalize().scale(MIN_FOLLOW_DISTANCE));
    }

    private void disappear() {
        if (!(mimic.level() instanceof ServerLevel level)) {
            mimic.discard();
            return;
        }

        level.sendParticles(
                ParticleTypes.LARGE_SMOKE,
                mimic.getX(),
                mimic.getY(),
                mimic.getZ(),
                30,
                0.3,
                0.5,
                0.3,
                0.02
        );

        level.playSound(
                null,
                mimic.blockPosition(),
                SoundEvents.SOUL_ESCAPE,
                SoundSource.HOSTILE,
                1.0F,
                0.8F
        );

        mimic.discard();
    }
}
