package dev.star.sealevelsails.physics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class SailGeometryVerification {
    private static final double EPSILON = 1.0E-12D;

    private SailGeometryVerification() {
    }

    public static void main(final String[] args) {
        verifiesFlatSailHasNoDirection();
        verifiesConcavityPointsTowardTheBulge();
        verifiesMirrorReversesDirection();
        verifiesHolesDrainCapturedRain();
        verifiesTranslationAndInputOrderDoNotChangeVolumes();
        verifiesIndependentAxesCombineDiagonally();
        verifiesOpposingVolumesCancelExactly();
        verifiesDisconnectedComponentsDoNotCreateFalseBasins();
        verifiesMultiLevelPriorityFlood();
    }

    private static void verifiesFlatSailHasNoDirection() {
        final List<SailGeometrySolver.Voxel> flat = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 3; z++) {
                flat.add(new SailGeometrySolver.Voxel(0, y, z));
            }
        }

        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(flat);
        require(result.eastVolume() == 0L && result.westVolume() == 0L,
                "A flat sail must not capture rain from either X direction");
        require(!result.hasDirection(), "A flat symmetric sail must not choose a thrust direction");
    }

    private static void verifiesConcavityPointsTowardTheBulge() {
        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(eastFacingBowl(0, 0, 0, false));
        require(result.eastVolume() == 1L, "The recessed east surface must capture one voxel of rain");
        require(result.westVolume() == 0L, "The convex west surface must not capture rain");
        require(result.biasX() == -1L, "An east-facing concavity must bulge and thrust west");
        requireClose(-1.0D, result.directionX(), "The selected direction must be west");
    }

    private static void verifiesMirrorReversesDirection() {
        final List<SailGeometrySolver.Voxel> mirrored = new ArrayList<>();
        for (final SailGeometrySolver.Voxel voxel : eastFacingBowl(0, 0, 0, false)) {
            mirrored.add(new SailGeometrySolver.Voxel(-voxel.x(), voxel.y(), voxel.z()));
        }

        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(mirrored);
        require(result.westVolume() == 1L && result.eastVolume() == 0L,
                "Mirroring the bowl must mirror its captured volume");
        requireClose(1.0D, result.directionX(), "The mirrored bowl must thrust east");
    }

    private static void verifiesHolesDrainCapturedRain() {
        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(eastFacingBowl(0, 0, 0, true));
        require(result.eastVolume() == 0L,
                "A missing center pixel must be treated as a drain rather than captured volume");
        require(!result.hasDirection(), "A drained surface must not generate a direction");
    }

    private static void verifiesTranslationAndInputOrderDoNotChangeVolumes() {
        final List<SailGeometrySolver.Voxel> original = eastFacingBowl(0, 0, 0, false);
        final List<SailGeometrySolver.Voxel> translated = new ArrayList<>();
        for (final SailGeometrySolver.Voxel voxel : original) {
            translated.add(new SailGeometrySolver.Voxel(voxel.x() + 100, voxel.y() - 20, voxel.z() + 37));
        }
        Collections.reverse(translated);

        final SailGeometrySolver.Result first = SailGeometrySolver.analyze(original);
        final SailGeometrySolver.Result second = SailGeometrySolver.analyze(translated);
        require(first.eastVolume() == second.eastVolume()
                        && first.westVolume() == second.westVolume()
                        && first.southVolume() == second.southVolume()
                        && first.northVolume() == second.northVolume(),
                "Translation and input order must not change captured volumes");
    }

    private static void verifiesIndependentAxesCombineDiagonally() {
        final List<SailGeometrySolver.Voxel> combined = eastFacingBowl(0, 0, 0, false);
        combined.addAll(southFacingBowl(20, 0, 20));

        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(combined);
        require(result.biasX() == -1L && result.biasZ() == -1L,
                "Independent west and north bulges must retain both components");
        requireClose(-Math.sqrt(0.5D), result.directionX(), "Diagonal X direction is incorrect");
        requireClose(-Math.sqrt(0.5D), result.directionZ(), "Diagonal Z direction is incorrect");
    }

    private static void verifiesOpposingVolumesCancelExactly() {
        final List<SailGeometrySolver.Voxel> combined = eastFacingBowl(0, 0, 0, false);
        for (final SailGeometrySolver.Voxel voxel : eastFacingBowl(0, 0, 0, false)) {
            combined.add(new SailGeometrySolver.Voxel(20 - voxel.x(), voxel.y(), voxel.z() + 20));
        }

        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(combined);
        require(result.eastVolume() == 1L && result.westVolume() == 1L,
                "Mirrored independent bowls must contribute equal opposing volumes");
        require(!result.hasDirection(), "Equal opposing captured volumes must cancel exactly");
    }

    private static void verifiesDisconnectedComponentsDoNotCreateFalseBasins() {
        final List<SailGeometrySolver.Voxel> projectedBowl = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 3; z++) {
                if (y == 1 && z == 1) {
                    projectedBowl.add(new SailGeometrySolver.Voxel(0, y, z));
                } else {
                    projectedBowl.add(new SailGeometrySolver.Voxel(1, y, z));
                }
            }
        }

        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(projectedBowl);
        require(result.eastVolume() == 0L,
                "Disconnected 3D components must not form one artificial projected basin");
    }

    private static void verifiesMultiLevelPriorityFlood() {
        final List<SailGeometrySolver.Voxel> steppedBowl = new ArrayList<>();
        for (int y = 0; y < 5; y++) {
            for (int z = 0; z < 5; z++) {
                final boolean outerRim = y == 0 || y == 4 || z == 0 || z == 4;
                final boolean center = y == 2 && z == 2;
                final int surfaceX = outerRim ? 3 : center ? 0 : 1;
                for (int x = 0; x <= surfaceX; x++) {
                    steppedBowl.add(new SailGeometrySolver.Voxel(x, y, z));
                }
            }
        }

        final SailGeometrySolver.Result result = SailGeometrySolver.analyze(steppedBowl);
        require(result.eastVolume() == 19L,
                "A multi-level basin must fill to its lowest enclosing rim");
        require(result.westVolume() == 0L,
                "The flat back of a multi-level basin must not capture rain");
    }

    private static List<SailGeometrySolver.Voxel> eastFacingBowl(final int offsetX, final int offsetY,
                                                                  final int offsetZ, final boolean hole) {
        final List<SailGeometrySolver.Voxel> voxels = new ArrayList<>();
        for (int y = 0; y < 3; y++) {
            for (int z = 0; z < 3; z++) {
                if (hole && y == 1 && z == 1) {
                    continue;
                }
                // A flat backing layer keeps the stepped voxel surface face-connected.
                voxels.add(new SailGeometrySolver.Voxel(offsetX, offsetY + y, offsetZ + z));
                if (y != 1 || z != 1) {
                    voxels.add(new SailGeometrySolver.Voxel(offsetX + 1, offsetY + y, offsetZ + z));
                }
            }
        }
        return voxels;
    }

    private static List<SailGeometrySolver.Voxel> southFacingBowl(final int offsetX, final int offsetY,
                                                                   final int offsetZ) {
        final List<SailGeometrySolver.Voxel> voxels = new ArrayList<>();
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                voxels.add(new SailGeometrySolver.Voxel(offsetX + x, offsetY + y, offsetZ));
                if (x != 1 || y != 1) {
                    voxels.add(new SailGeometrySolver.Voxel(offsetX + x, offsetY + y, offsetZ + 1));
                }
            }
        }
        return voxels;
    }

    private static void requireClose(final double expected, final double actual, final String message) {
        require(Math.abs(expected - actual) <= EPSILON,
                message + ": expected " + expected + ", got " + actual);
    }

    private static void require(final boolean condition, final String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
