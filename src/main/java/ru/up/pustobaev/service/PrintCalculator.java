package ru.up.pustobaev.service;

/**
 * Расчёты предметной области «3D-печать» (новая функция №1).
 * Класс не зависит от БД и UI, поэтому полностью покрывается модульными тестами.
 */
public final class PrintCalculator {
    /** Минимальная и максимальная длительность демонстрационной симуляции, сек. */
    public static final int MIN_SIMULATION_SEC = 10;
    public static final int MAX_SIMULATION_SEC = 120;
    /** Пороги остатка катушки, г. */
    public static final int CRITICAL_GRAMS = 200;
    public static final int LOW_GRAMS = 500;

    public enum StockLevel {
        CRITICAL("Критический остаток"), LOW("Мало"), OK("Достаточно");

        private final String title;

        StockLevel(String title) {
            this.title = title;
        }

        public String getTitle() {
            return title;
        }
    }

    private PrintCalculator() { }

    /**
     * Длительность симуляции печати: вес × 60 / скорость, ограниченная диапазоном 10–120 с.
     * @param weightGrams вес модели, г (> 0)
     * @param printSpeedMax максимальная скорость принтера, мм/с (если ≤ 0 — считается 1)
     */
    public static int simulationDurationSec(int weightGrams, int printSpeedMax) {
        if (weightGrams <= 0) {
            throw new IllegalArgumentException("Вес модели должен быть больше нуля");
        }
        long raw = (long) weightGrams * 60 / Math.max(printSpeedMax, 1);
        return (int) Math.max(MIN_SIMULATION_SEC, Math.min(MAX_SIMULATION_SEC, raw));
    }

    /** Прирост прогресса (в процентах) за одну секунду симуляции. */
    public static double progressStepPerSecond(int durationSec) {
        if (durationSec <= 0) {
            throw new IllegalArgumentException("Длительность должна быть больше нуля");
        }
        return 100.0 / durationSec;
    }

    /** Новое значение прогресса после очередного шага (не больше 100). */
    public static int nextProgress(double current, double step) {
        return (int) Math.min(100, Math.floor(current + step));
    }

    public static boolean hasEnoughMaterial(int remainingGrams, int modelWeightGrams) {
        return remainingGrams >= modelWeightGrams;
    }

    /** Остаток после печати; исключение, если пластика не хватает. */
    public static int remainingAfterPrint(int remainingGrams, int modelWeightGrams) {
        if (!hasEnoughMaterial(remainingGrams, modelWeightGrams)) {
            throw new IllegalStateException("Недостаточно пластика. Нужно: " + modelWeightGrams
                    + " г, осталось: " + remainingGrams + " г");
        }
        return remainingGrams - modelWeightGrams;
    }

    public static StockLevel stockLevel(int remainingGrams) {
        if (remainingGrams < CRITICAL_GRAMS) {
            return StockLevel.CRITICAL;
        }
        if (remainingGrams < LOW_GRAMS) {
            return StockLevel.LOW;
        }
        return StockLevel.OK;
    }

    /** Сколько моделей данного веса можно напечатать из катушки. */
    public static int copiesPossible(int remainingGrams, int modelWeightGrams) {
        if (modelWeightGrams <= 0) {
            return 0;
        }
        return Math.max(0, remainingGrams) / modelWeightGrams;
    }

    /** Стоимость пластика на модель, руб.: вес (г) × цена за кг / 1000, округление до копеек. */
    public static double materialCost(int weightGrams, double pricePerKg) {
        if (weightGrams < 0 || pricePerKg < 0) {
            throw new IllegalArgumentException("Вес и цена не могут быть отрицательными");
        }
        return Math.round(weightGrams * pricePerKg / 1000.0 * 100.0) / 100.0;
    }

    /** Человекочитаемая длительность: 75 -> "1 мин 15 с". */
    public static String formatDuration(int seconds) {
        int s = Math.max(0, seconds);
        return s >= 60 ? (s / 60) + " мин " + (s % 60) + " с" : s + " с";
    }
}
