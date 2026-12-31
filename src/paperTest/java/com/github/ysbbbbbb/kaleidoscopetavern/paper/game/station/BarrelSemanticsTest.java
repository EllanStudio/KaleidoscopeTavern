package com.github.ysbbbbbb.kaleidoscopetavern.paper.game.station;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BarrelSemanticsTest {
    @Test
    void onlyTheCeilingLayerCanOperateTheLid() {
        assertEquals(BarrelSemantics.Hit.BODY, BarrelSemantics.classify(0, 1.998, 0));
        assertEquals(BarrelSemantics.Hit.TOP_RIM, BarrelSemantics.classify(1, 2.25, 0));
        assertEquals(BarrelSemantics.Hit.TOP_RIM, BarrelSemantics.classify(-1, 2.75, 1));
    }

    @Test
    void onlyIndexFourCanAccessContents() {
        assertEquals(BarrelSemantics.Hit.TOP_CENTER, BarrelSemantics.classify(0, 2.4, 0));
        assertEquals(BarrelSemantics.Hit.TOP_CENTER, BarrelSemantics.classify(0.5, 3, -0.5));
        assertEquals(BarrelSemantics.Hit.TOP_RIM, BarrelSemantics.classify(0.5011, 2.4, 0));
    }

    @Test
    void pointsOutsideTheMultiblockAreNotTopClicks() {
        assertEquals(BarrelSemantics.Hit.BODY, BarrelSemantics.classify(1.6, 2.5, 0));
        assertEquals(BarrelSemantics.Hit.BODY, BarrelSemantics.classify(0, 3.1, 0));
    }

    @Test
    void fullBarrelAcceptsFourMatchingBucketsAndLocksBothDirectionsAfterIngredients() {
        String juice = "kaleidoscope_tavern:grape_juice";
        assertTrue(BarrelSemantics.canFill(0, null, juice, false));
        for (int amount : new int[]{1_000, 2_000, 3_000}) {
            assertTrue(BarrelSemantics.canFill(amount, juice, juice, false));
            assertFalse(BarrelSemantics.canFill(amount, juice, "minecraft:water", false));
            assertFalse(BarrelSemantics.ready(amount, juice));
        }
        assertTrue(BarrelSemantics.ready(4_000, juice));
        assertFalse(BarrelSemantics.ready(4_000, ""));
        assertFalse(BarrelSemantics.ready(4_000, null));
        assertFalse(BarrelSemantics.canFill(4_000, juice, juice, false));
        assertFalse(BarrelSemantics.canFill(3_000, juice, juice, true));
        assertTrue(BarrelSemantics.canDrain(4_000, false));
        assertFalse(BarrelSemantics.canDrain(4_000, true));
        assertFalse(BarrelSemantics.canDrain(0, false));
    }

    @Test
    void everyQualityChangesAtItsExactCumulativeWorldTick() {
        long start = 5_000_000_000L;
        long due = start + 2_400;
        int[] minutes = {2, 6, 12, 20, 30};
        for (int index = 0; index < minutes.length; index++) {
            long boundary = start + minutes[index] * 1_200L;
            var before = BarrelSemantics.advance(1, due, 2_400, boundary - 1);
            assertEquals(index + 1, before.level());
            assertEquals(1, before.remainingTicks(boundary - 1));
            var after = BarrelSemantics.advance(1, due, 2_400, boundary);
            assertEquals(index + 2, after.level());
            assertEquals(index == 4 ? 0 : (index + 2) * 2_400, after.remainingTicks(boundary));
        }
        assertEquals(new BarrelSemantics.BrewState(6, 0),
                BarrelSemantics.advance(6, 0, 2_400, start + 1_000_000));
    }

    @Test
    void lateSparseChecksAndPartialTapsNeverRestartTheClock() {
        var sparse = BarrelSemantics.advance(1, 2_400, 2_400, 2_425);
        assertEquals(new BarrelSemantics.BrewState(2, 7_200), sparse);
        var tap = BarrelSemantics.advance(sparse.level(), sparse.dueTick(), 2_400, 7_190 + 30);
        assertEquals(new BarrelSemantics.BrewState(3, 14_400), tap);
        assertEquals(tap, BarrelSemantics.advance(tap.level(), tap.dueTick(), 2_400, 7_221));
        assertEquals(new BarrelSemantics.BrewState(5, 150),
                BarrelSemantics.advance(1, 10, 10, 107));
        assertEquals(6, BarrelSemantics.advance(1, 10, 10, 150).level());
        assertEquals(0, BarrelSemantics.advance(0, 0, 2_400, 1_000).level());
    }

    @Test
    void onlyClosedBatchesBelowMaximumNeedSparseTicks() {
        assertFalse(BarrelSemantics.needsTick(true, 1));
        assertFalse(BarrelSemantics.needsTick(false, 0));
        assertTrue(BarrelSemantics.needsTick(false, 1));
        assertTrue(BarrelSemantics.needsTick(false, 5));
        assertFalse(BarrelSemantics.needsTick(false, 6));
        assertFalse(BarrelSemantics.needsTick(false, 99));
    }

    @Test
    void countdownNeverShowsZeroBeforeTheBoundary() {
        assertEquals("0:00", BarrelSemantics.formatTickDuration(-97));
        assertEquals("0:01", BarrelSemantics.formatTickDuration(1));
        assertEquals("0:01", BarrelSemantics.formatTickDuration(20));
        assertEquals("2:00", BarrelSemantics.formatTickDuration(2_400));
        assertEquals("61:01", BarrelSemantics.formatTickDuration(73_220));
    }

    @Test
    void tapFailuresUseTheSourceCheckOrder() {
        assertEquals(BarrelSemantics.TapExtractStatus.NOT_BREWING,
                BarrelSemantics.tapExtractStatus(false, 0, false));
        assertEquals(BarrelSemantics.TapExtractStatus.EMPTY,
                BarrelSemantics.tapExtractStatus(true, 0, false));
        assertEquals(BarrelSemantics.TapExtractStatus.INVALID_CONTAINER,
                BarrelSemantics.tapExtractStatus(true, 1, false));
        assertEquals(BarrelSemantics.TapExtractStatus.READY,
                BarrelSemantics.tapExtractStatus(true, 1, true));
    }
}
