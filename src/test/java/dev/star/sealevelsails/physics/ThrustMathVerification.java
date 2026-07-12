package dev.star.sealevelsails.physics;

public final class ThrustMathVerification {
    private static final double EPSILON = 1.0E-12D;

    private ThrustMathVerification() {
    }

    public static void main(final String[] args) {
        require(ThrustMath.isAtOrBelowActivationHeight(63.5D, 63.5D),
                "The configured height boundary must be inclusive");
        require(ThrustMath.isAtOrBelowActivationHeight(63.499D, 63.5D),
                "A sail below the boundary must be active");
        require(!ThrustMath.isAtOrBelowActivationHeight(63.501D, 63.5D),
                "A sail above the boundary must be inactive");

        requireClose(1.1D, ThrustMath.impulseMagnitude(11.0D, 2, 0.05D),
                "Impulse must scale with sail count and physics time step");
        requireClose(0.0D, ThrustMath.impulseMagnitude(0.0D, 5, 0.05D),
                "Zero thrust must not create impulse");
        requireClose(0.0D, ThrustMath.impulseMagnitude(11.0D, 0, 0.05D),
                "Zero active sails must not create impulse");
        requireClose(0.0D, ThrustMath.impulseMagnitude(11.0D, 5, 0.0D),
                "A non-positive physics step must not create impulse");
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
