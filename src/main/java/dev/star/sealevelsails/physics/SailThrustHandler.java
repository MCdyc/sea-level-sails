package dev.star.sealevelsails.physics;

import com.simibubi.create.content.contraptions.bearing.SailBlock;
import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.companion.math.Pose3d;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.star.sealevelsails.config.SeaLevelSailsConfig;
import org.joml.Vector3d;

public final class SailThrustHandler {
    private static final double HORIZONTAL_EPSILON = 1.0E-6D;

    private SailThrustHandler() {
    }

    public static void onPrePhysicsTick(final ForgeSablePrePhysicsTickEvent event) {
        final double thrustPerSail = SeaLevelSailsConfig.THRUST_PER_SAIL.getAsDouble();
        if (thrustPerSail <= 0.0D) {
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(event.getPhysicsSystem().getLevel());
        if (!(container instanceof final ServerSubLevelContainer serverContainer)) {
            return;
        }

        final double maximumHeight = SeaLevelSailsConfig.MAXIMUM_THRUST_HEIGHT.getAsDouble();
        for (final ServerSubLevel subLevel : serverContainer.getAllSubLevels()) {
            if (!subLevel.isRemoved()) {
                applyThrust(subLevel, thrustPerSail, maximumHeight, event.getTimeStep());
            }
        }
    }

    private static void applyThrust(final ServerSubLevel subLevel, final double thrustPerSail,
                                    final double maximumHeight, final double timeStep) {
        final Pose3d pose = subLevel.logicalPose();
        final Vector3d localSailCenter = new Vector3d();
        final Vector3d worldSailCenter = new Vector3d();
        final Vector3d combinedLocalCenter = new Vector3d();
        int activeSails = 0;

        for (final BlockSubLevelLiftProvider.LiftProviderContext context : subLevel.getPlot().getLiftProviders()) {
            if (!(context.state().getBlock() instanceof final SailBlock sail)
                    || sail.isFrame()
                    || !isHorizontallyPlaced(context)) {
                continue;
            }

            localSailCenter.set(
                    context.pos().getX() + 0.5D,
                    context.pos().getY() + 0.5D,
                    context.pos().getZ() + 0.5D
            );
            pose.transformPosition(localSailCenter, worldSailCenter);

            if (!ThrustMath.isAtOrBelowActivationHeight(worldSailCenter.y(), maximumHeight)) {
                continue;
            }

            combinedLocalCenter.add(localSailCenter);
            activeSails++;
        }

        final double impulseMagnitude = ThrustMath.impulseMagnitude(thrustPerSail, activeSails, timeStep);
        if (impulseMagnitude <= 0.0D) {
            return;
        }

        combinedLocalCenter.div(activeSails);
        final Vector3d worldUpImpulse = new Vector3d(0.0D, impulseMagnitude, 0.0D);
        final Vector3d localImpulse = pose.transformNormalInverse(worldUpImpulse, new Vector3d());

        // Equal, parallel forces can be combined at their centroid without changing
        // their net force or torque. This keeps large sail decks inexpensive to tick.
        final QueuedForceGroup liftForces = subLevel.getOrCreateQueuedForceGroup(ForceGroups.LIFT.get());
        liftForces.applyAndRecordPointForce(combinedLocalCenter, localImpulse);
    }

    private static boolean isHorizontallyPlaced(final BlockSubLevelLiftProvider.LiftProviderContext context) {
        return Math.abs(Math.abs(context.dir().y) - 1.0D) <= HORIZONTAL_EPSILON;
    }
}
