package com.github.ysbbbbbb.kaleidoscopetavern.paper.game.station;

/**
 * Hit classification for the Forge barrel's 3x3x3 multiblock.
 *
 * <p>The source block only routes interactions from the nine blocks in its
 * ceiling layer.  The centre block (INDEX=4) owns fluid/ingredient access;
 * the other eight ceiling blocks only operate the lid.</p>
 */
public final class BarrelSemantics {
    static final int CAPACITY = 4_000;
    static final int BUCKET = 1_000;
    static final int SLOTS = 4;
    private static final double EPSILON = 1.0E-3;

    private BarrelSemantics() {
    }

    enum Hit {
        BODY,
        TOP_RIM,
        TOP_CENTER
    }

    /** Failure order used by {@code BarrelBlockEntity.canTapExtract}. */
    public enum TapExtractStatus {
        READY,
        NOT_BREWING,
        EMPTY,
        INVALID_CONTAINER
    }

    /** A sparse wake, a player query and tap completion all use the same world-tick deadline. */
    static BrewState advance(int level, long dueTick, int unitTicks, long now) {
        if (level < 1) return new BrewState(0, 0);
        while (level < 6 && now >= dueTick) {
            level++;
            dueTick += (long) Math.max(1, unitTicks) * level;
        }
        return level >= 6 ? new BrewState(6, 0) : new BrewState(level, dueTick);
    }

    record BrewState(int level, long dueTick) {
        long remainingTicks(long now) {
            return Math.max(0L, dueTick - now);
        }
    }

    static boolean canFill(int amount, String current, String incoming, boolean hasIngredients) {
        return !hasIngredients && amount >= 0 && amount <= CAPACITY - BUCKET
                && (amount == 0 || incoming.equals(current));
    }

    static boolean canDrain(int amount, boolean hasIngredients) {
        return !hasIngredients && amount >= BUCKET;
    }

    static boolean ready(int amount, String fluid) {
        return amount == CAPACITY && fluid != null && !fluid.isBlank();
    }

    static boolean needsTick(boolean open, int level) {
        return !open && level >= 1 && level < 6;
    }

    static String formatTickDuration(long ticks) {
        long totalSeconds = Math.ceilDiv(Math.max(0L, ticks), 20L);
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return minutes + ":" + (seconds < 10 ? "0" : "") + seconds;
    }

    static TapExtractStatus tapExtractStatus(boolean brewing, int outputCount,
                                             boolean carrierRecipeValid) {
        if (!brewing) {
            return TapExtractStatus.NOT_BREWING;
        }
        if (outputCount <= 0) {
            return TapExtractStatus.EMPTY;
        }
        return carrierRecipeValid ? TapExtractStatus.READY : TapExtractStatus.INVALID_CONTAINER;
    }

    static Hit classify(double sourceX, double sourceY, double sourceZ) {
        if (sourceY < 2 - EPSILON || sourceY > 3 + EPSILON
                || Math.abs(sourceX) > 1.5 + EPSILON
                || Math.abs(sourceZ) > 1.5 + EPSILON) {
            return Hit.BODY;
        }
        if (Math.abs(sourceX) <= 0.5 + EPSILON
                && Math.abs(sourceZ) <= 0.5 + EPSILON) {
            return Hit.TOP_CENTER;
        }
        return Hit.TOP_RIM;
    }
}
