package dev.star.sealevelsails.physics;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/**
 * Builds four sparse depth surfaces from nautical-sail voxels and runs a
 * priority-flood rain-capture simulation on each one. Missing projected cells
 * are drains, so holes and torn edges cannot hold virtual water.
 */
public final class SailGeometrySolver {
    private static final int[][] VOXEL_NEIGHBORS = {
            {1, 0, 0}, {-1, 0, 0},
            {0, 1, 0}, {0, -1, 0},
            {0, 0, 1}, {0, 0, -1}
    };
    private static final int[][] SURFACE_NEIGHBORS = {
            {1, 0}, {-1, 0}, {0, 1}, {0, -1}
    };
    private static final Comparator<FloodNode> FLOOD_ORDER = Comparator
            .comparingLong(FloodNode::level)
            .thenComparingLong(FloodNode::cell);

    private SailGeometrySolver() {
    }

    public static Result analyze(final Collection<Voxel> sailVoxels) {
        if (sailVoxels.isEmpty()) {
            return Result.EMPTY;
        }

        final Set<Voxel> remaining = new HashSet<>(sailVoxels);
        if (remaining.isEmpty()) {
            return Result.EMPTY;
        }
        final int sailCount = remaining.size();

        double centerX = 0.0D;
        double centerY = 0.0D;
        double centerZ = 0.0D;
        for (final Voxel voxel : remaining) {
            centerX += voxel.x() + 0.5D;
            centerY += voxel.y() + 0.5D;
            centerZ += voxel.z() + 0.5D;
        }

        long eastVolume = 0L;
        long westVolume = 0L;
        long southVolume = 0L;
        long northVolume = 0L;
        final ArrayDeque<Voxel> queue = new ArrayDeque<>();

        while (!remaining.isEmpty()) {
            final Voxel first = remaining.iterator().next();
            remaining.remove(first);
            queue.addLast(first);

            final List<Voxel> component = new ArrayList<>();
            while (!queue.isEmpty()) {
                final Voxel current = queue.removeFirst();
                component.add(current);

                for (final int[] offset : VOXEL_NEIGHBORS) {
                    final Voxel neighbor = new Voxel(
                            current.x() + offset[0],
                            current.y() + offset[1],
                            current.z() + offset[2]
                    );
                    if (remaining.remove(neighbor)) {
                        queue.addLast(neighbor);
                    }
                }
            }

            final Volumes componentVolumes = analyzeComponent(component);
            eastVolume += componentVolumes.east();
            westVolume += componentVolumes.west();
            southVolume += componentVolumes.south();
            northVolume += componentVolumes.north();
        }

        return new Result(
                eastVolume,
                westVolume,
                southVolume,
                northVolume,
                centerX / sailCount,
                centerY / sailCount,
                centerZ / sailCount,
                sailCount
        );
    }

    private static Volumes analyzeComponent(final List<Voxel> component) {
        final Map<Long, AxisRange> xProjection = new HashMap<>();
        final Map<Long, AxisRange> zProjection = new HashMap<>();

        for (final Voxel voxel : component) {
            xProjection.compute(pack(voxel.z(), voxel.y()),
                    (ignored, range) -> include(range, voxel.x()));
            zProjection.compute(pack(voxel.x(), voxel.y()),
                    (ignored, range) -> include(range, voxel.z()));
        }

        return new Volumes(
                trappedVolume(xProjection, Surface.EAST),
                trappedVolume(xProjection, Surface.WEST),
                trappedVolume(zProjection, Surface.SOUTH),
                trappedVolume(zProjection, Surface.NORTH)
        );
    }

    private static AxisRange include(final AxisRange range, final int coordinate) {
        if (range == null) {
            return new AxisRange(coordinate, coordinate);
        }
        range.min = Math.min(range.min, coordinate);
        range.max = Math.max(range.max, coordinate);
        return range;
    }

    private static long trappedVolume(final Map<Long, AxisRange> projection, final Surface surface) {
        if (projection.isEmpty()) {
            return 0L;
        }

        final Set<Long> visited = new HashSet<>();
        final PriorityQueue<FloodNode> frontier = new PriorityQueue<>(FLOOD_ORDER);

        for (final Map.Entry<Long, AxisRange> entry : projection.entrySet()) {
            if (isBoundary(entry.getKey(), projection) && visited.add(entry.getKey())) {
                frontier.add(new FloodNode(entry.getKey(), surface.height(entry.getValue())));
            }
        }

        long volume = 0L;
        while (!frontier.isEmpty()) {
            final FloodNode current = frontier.remove();
            final int first = unpackFirst(current.cell());
            final int second = unpackSecond(current.cell());

            for (final int[] offset : SURFACE_NEIGHBORS) {
                final long neighborCell = pack(first + offset[0], second + offset[1]);
                final AxisRange neighborRange = projection.get(neighborCell);
                if (neighborRange == null || !visited.add(neighborCell)) {
                    continue;
                }

                final long neighborHeight = surface.height(neighborRange);
                if (current.level() > neighborHeight) {
                    volume += current.level() - neighborHeight;
                }
                frontier.add(new FloodNode(neighborCell, Math.max(current.level(), neighborHeight)));
            }
        }

        return volume;
    }

    private static boolean isBoundary(final long cell, final Map<Long, AxisRange> projection) {
        final int first = unpackFirst(cell);
        final int second = unpackSecond(cell);
        for (final int[] offset : SURFACE_NEIGHBORS) {
            if (!projection.containsKey(pack(first + offset[0], second + offset[1]))) {
                return true;
            }
        }
        return false;
    }

    private static long pack(final int first, final int second) {
        return ((long) first << 32) ^ (second & 0xFFFF_FFFFL);
    }

    private static int unpackFirst(final long packed) {
        return (int) (packed >> 32);
    }

    private static int unpackSecond(final long packed) {
        return (int) packed;
    }

    public record Voxel(int x, int y, int z) {
    }

    public record Result(long eastVolume, long westVolume, long southVolume, long northVolume,
                         double centerX, double centerY, double centerZ, int sailCount) {
        public static final Result EMPTY = new Result(0L, 0L, 0L, 0L, 0.0D, 0.0D, 0.0D, 0);

        /** A positive X bias points east; a negative bias points west. */
        public long biasX() {
            return this.westVolume - this.eastVolume;
        }

        /** A positive Z bias points south; a negative bias points north. */
        public long biasZ() {
            return this.northVolume - this.southVolume;
        }

        public boolean hasDirection() {
            return this.biasX() != 0L || this.biasZ() != 0L;
        }

        public double directionX() {
            final double magnitude = Math.hypot((double) this.biasX(), (double) this.biasZ());
            return magnitude == 0.0D ? 0.0D : this.biasX() / magnitude;
        }

        public double directionZ() {
            final double magnitude = Math.hypot((double) this.biasX(), (double) this.biasZ());
            return magnitude == 0.0D ? 0.0D : this.biasZ() / magnitude;
        }
    }

    private enum Surface {
        EAST {
            @Override
            long height(final AxisRange range) {
                return (long) range.max + 1L;
            }
        },
        WEST {
            @Override
            long height(final AxisRange range) {
                return -(long) range.min;
            }
        },
        SOUTH {
            @Override
            long height(final AxisRange range) {
                return (long) range.max + 1L;
            }
        },
        NORTH {
            @Override
            long height(final AxisRange range) {
                return -(long) range.min;
            }
        };

        abstract long height(AxisRange range);
    }

    private static final class AxisRange {
        private int min;
        private int max;

        private AxisRange(final int min, final int max) {
            this.min = min;
            this.max = max;
        }
    }

    private record FloodNode(long cell, long level) {
    }

    private record Volumes(long east, long west, long south, long north) {
    }
}
