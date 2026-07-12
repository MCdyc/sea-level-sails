package dev.star.sealevelsails.physics;

public final class ThrustMath {
    private ThrustMath() {
    }

    public static boolean isAtOrBelowActivationHeight(final double sailWorldY, final double maximumHeight) {
        return sailWorldY <= maximumHeight;
    }

    public static double impulseMagnitude(final double thrustPerSail, final int sailCount, final double timeStep) {
        if (thrustPerSail <= 0.0D || sailCount <= 0 || timeStep <= 0.0D) {
            return 0.0D;
        }
        return thrustPerSail * sailCount * timeStep;
    }
}
