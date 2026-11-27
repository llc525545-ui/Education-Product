package ru.up.pustobaev.service;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Модульные тесты расчётов печати. */
public class PrintCalculatorTest {

    @Test
    public void durationIsWeightTimes60DividedBySpeed() {
        assertEquals(30, PrintCalculator.simulationDurationSec(100, 200)); // 100*60/200
    }

    @Test
    public void durationIsClampedToMinimum() {
        assertEquals(PrintCalculator.MIN_SIMULATION_SEC, PrintCalculator.simulationDurationSec(5, 500));
    }

    @Test
    public void durationIsClampedToMaximum() {
        assertEquals(PrintCalculator.MAX_SIMULATION_SEC, PrintCalculator.simulationDurationSec(5000, 100));
    }

    @Test
    public void zeroSpeedDoesNotCauseDivisionByZero() {
        assertEquals(PrintCalculator.MAX_SIMULATION_SEC, PrintCalculator.simulationDurationSec(50, 0));
    }

    @Test(expected = IllegalArgumentException.class)
    public void nonPositiveWeightIsRejected() {
        PrintCalculator.simulationDurationSec(0, 100);
    }

    @Test
    public void progressStepAndNextProgress() {
        double step = PrintCalculator.progressStepPerSecond(40);
        assertEquals(2.5, step, 1e-9);
        assertEquals(100, PrintCalculator.nextProgress(99.0, step)); // не больше 100
        assertEquals(12, PrintCalculator.nextProgress(10.0, step));
    }

    @Test
    public void materialSufficiencyBoundary() {
        assertTrue(PrintCalculator.hasEnoughMaterial(52, 52));   // ровно столько, сколько нужно
        assertFalse(PrintCalculator.hasEnoughMaterial(51, 52));
        assertEquals(0, PrintCalculator.remainingAfterPrint(52, 52));
    }

    @Test(expected = IllegalStateException.class)
    public void remainingAfterPrintFailsWhenNotEnough() {
        PrintCalculator.remainingAfterPrint(150, 210);
    }

    @Test
    public void stockLevels() {
        assertEquals(PrintCalculator.StockLevel.CRITICAL, PrintCalculator.stockLevel(199));
        assertEquals(PrintCalculator.StockLevel.LOW, PrintCalculator.stockLevel(200));
        assertEquals(PrintCalculator.StockLevel.LOW, PrintCalculator.stockLevel(499));
        assertEquals(PrintCalculator.StockLevel.OK, PrintCalculator.stockLevel(500));
    }

    @Test
    public void copiesAndCost() {
        assertEquals(19, PrintCalculator.copiesPossible(1000, 52));
        assertEquals(0, PrintCalculator.copiesPossible(1000, 0));
        assertEquals(78.0, PrintCalculator.materialCost(52, 1500.0), 0.001);
    }

    @Test
    public void formatDuration() {
        assertEquals("45 с", PrintCalculator.formatDuration(45));
        assertEquals("1 мин 15 с", PrintCalculator.formatDuration(75));
    }
}
