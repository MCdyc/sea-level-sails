package dev.star.sealevelsails.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class SeaLevelSailsConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue THRUST_PER_SAIL;
    public static final ModConfigSpec.DoubleValue MAXIMUM_THRUST_HEIGHT;

    static {
        final ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment("Physics settings for horizontal windmill sails on Sable sub-levels.")
                .push("physics");

        THRUST_PER_SAIL = builder
                .comment(
                        "Constant upward force produced by each eligible horizontal sail, in Sable pixel-newtons (pN).",
                        "The default 11 pN approximately balances one 1 kpg block under Sable's default gravity."
                )
                .defineInRange("thrustPerSail", 11.0D, 0.0D, 1_000_000.0D);

        MAXIMUM_THRUST_HEIGHT = builder
                .comment(
                        "Maximum world-space Y coordinate of a sail's center at which thrust is produced.",
                        "63.5 includes sails placed in the Y=63 block layer at the vanilla Overworld sea level.",
                        "Sails whose centers are above this value do not receive the extra thrust."
                )
                .defineInRange("maximumThrustHeight", 63.5D, -30_000_000.0D, 30_000_000.0D);

        builder.pop();
        SPEC = builder.build();
    }

    private SeaLevelSailsConfig() {
    }
}
