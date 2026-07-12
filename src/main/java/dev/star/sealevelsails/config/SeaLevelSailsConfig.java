package dev.star.sealevelsails.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SeaLevelSailsConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue THRUST_PER_SAIL;
    public static final ModConfigSpec.IntValue MAXIMUM_ANALYZED_SAILS;

    static {
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Physics settings for nautical sails on Sable sub-levels.")
                .push("physics");

        THRUST_PER_SAIL = builder
                .comment(
                        "Propulsive force produced by each nautical sail block, in Sable pixel-newtons (pN).",
                        "Captured rain volume determines direction only; sail count determines force magnitude."
                )
                .defineInRange("thrustPerSail", 11.0D, 0.0D, 1_000_000.0D);

        MAXIMUM_ANALYZED_SAILS = builder
                .comment(
                        "Safety limit for one assembled structure's geometry analysis.",
                        "Structures above this number of nautical sails produce no thrust until reduced or the limit is raised."
                )
                .defineInRange("maximumAnalyzedSails", 65_536, 1, 1_000_000);

        builder.pop();
        SPEC = builder.build();
    }

    private SeaLevelSailsConfig() {
    }
}
