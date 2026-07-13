package dev.star.sealevelsails.physics;

import dev.ryanhcode.sable.api.block.BlockSubLevelLiftProvider;
import dev.ryanhcode.sable.api.physics.force.ForceGroups;
import dev.ryanhcode.sable.api.physics.force.QueuedForceGroup;
import dev.ryanhcode.sable.api.sublevel.ServerSubLevelContainer;
import dev.ryanhcode.sable.api.sublevel.SubLevelContainer;
import dev.ryanhcode.sable.neoforge.event.ForgeSablePrePhysicsTickEvent;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import dev.star.sealevelsails.SeaLevelSails;
import dev.star.sealevelsails.config.SeaLevelSailsConfig;
import dev.star.sealevelsails.content.NauticalSailBlock;
import net.minecraft.core.BlockPos;
import org.joml.Vector3d;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

public final class NauticalSailThrustHandler {
    private static final Map<ServerSubLevel, CacheEntry> CACHE = new WeakHashMap<>();

    private NauticalSailThrustHandler() {
    }

    public static void onPrePhysicsTick(final ForgeSablePrePhysicsTickEvent event) {
        final double thrustPerSail = SeaLevelSailsConfig.THRUST_PER_SAIL.getAsDouble();
        if (thrustPerSail <= 0.0D || event.getTimeStep() <= 0.0D) {
            return;
        }

        final SubLevelContainer container = SubLevelContainer.getContainer(event.getPhysicsSystem().getLevel());
        if (!(container instanceof final ServerSubLevelContainer serverContainer)) {
            return;
        }

        final long gameTime = event.getPhysicsSystem().getLevel().getGameTime();
        final int analysisLimit = SeaLevelSailsConfig.MAXIMUM_ANALYZED_SAILS.getAsInt();
        for (final ServerSubLevel subLevel : serverContainer.getAllSubLevels()) {
            if (subLevel.isRemoved()) {
                continue;
            }

            final CacheEntry cache = CACHE.computeIfAbsent(subLevel, ignored -> new CacheEntry());
            cache.refresh(subLevel, gameTime, analysisLimit);
            applyCachedThrust(subLevel, cache, thrustPerSail, event.getTimeStep());
        }
    }

    private static void applyCachedThrust(final ServerSubLevel subLevel, final CacheEntry cache,
                                          final double thrustPerSail, final double timeStep) {
        final SailGeometrySolver.Result geometry = cache.geometry;
        if (cache.anyPowered || !geometry.hasDirection() || geometry.sailCount() == 0
                || subLevel.getMassTracker() == null
                || subLevel.getMassTracker().getCenterOfMass() == null) {
            return;
        }

        final double impulseMagnitude = thrustPerSail * geometry.sailCount() * timeStep;
        final Vector3d localImpulse = new Vector3d(
                geometry.directionX() * impulseMagnitude,
                0.0D,
                geometry.directionZ() * impulseMagnitude
        );
        final Vector3d localSailCenter = new Vector3d(
                geometry.centerX(),
                geometry.centerY(),
                geometry.centerZ()
        );

        final QueuedForceGroup propulsion =
                subLevel.getOrCreateQueuedForceGroup(ForceGroups.PROPULSION.get());
        propulsion.applyAndRecordPointForce(localSailCenter, localImpulse);
    }

    private static final class CacheEntry {
        private Set<Long> positions = new HashSet<>();
        private Set<Long> observedPositions = new HashSet<>();
        private SailGeometrySolver.Result geometry = SailGeometrySolver.Result.EMPTY;
        private long lastValidatedGameTime = Long.MIN_VALUE;
        private int lastAnalysisLimit = -1;
        private boolean anyPowered;

        private void refresh(final ServerSubLevel subLevel, final long gameTime, final int analysisLimit) {
            if (this.lastValidatedGameTime == gameTime) {
                return;
            }
            this.lastValidatedGameTime = gameTime;
            this.anyPowered = false;
            this.observedPositions.clear();

            for (final BlockSubLevelLiftProvider.LiftProviderContext context
                    : subLevel.getPlot().getLiftProviders()) {
                if (!(context.state().getBlock() instanceof NauticalSailBlock)) {
                    continue;
                }

                this.observedPositions.add(context.pos().asLong());
                if (context.state().getValue(NauticalSailBlock.POWERED)) {
                    this.anyPowered = true;
                }
            }

            if (this.lastAnalysisLimit == analysisLimit && this.observedPositions.equals(this.positions)) {
                return;
            }

            this.lastAnalysisLimit = analysisLimit;
            if (this.observedPositions.size() > analysisLimit) {
                this.geometry = SailGeometrySolver.Result.EMPTY;
                SeaLevelSails.LOGGER.warn(
                        "Skipping nautical-sail geometry with {} blocks on {}: configured limit is {}",
                        this.observedPositions.size(), subLevel, analysisLimit
                );
            } else {
                final List<SailGeometrySolver.Voxel> voxels = new ArrayList<>(this.observedPositions.size());
                for (final long packedPos : this.observedPositions) {
                    final BlockPos pos = BlockPos.of(packedPos);
                    voxels.add(new SailGeometrySolver.Voxel(pos.getX(), pos.getY(), pos.getZ()));
                }
                this.geometry = SailGeometrySolver.analyze(voxels);
            }

            final Set<Long> previousPositions = this.positions;
            this.positions = this.observedPositions;
            this.observedPositions = previousPositions;
            this.observedPositions.clear();
        }
    }
}
