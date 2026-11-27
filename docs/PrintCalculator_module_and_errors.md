# Модуль PrintCalculator — описание и список ожидаемых ошибок

**Назначение.** `ru.up.pustobaev.service.PrintCalculator` выполняет расчёты предметной области
«3D-печать»: длительность симуляции печати, прирост прогресса, достаточность пластика,
остаток катушки после печати, уровень запаса, количество возможных копий, стоимость пластика.
Модуль не зависит от БД и интерфейса и полностью покрыт модульными тестами (`PrintCalculatorTest`, 11 тестов).

| Метод | Вход | Результат |
|---|---|---|
| `simulationDurationSec(weight, speed)` | вес, г (> 0); скорость, мм/с | вес·60/скорость, ограничено 10–120 с |
| `progressStepPerSecond(duration)` | длительность, с (> 0) | 100 / длительность, % |
| `nextProgress(current, step)` | текущий прогресс, шаг | ⌊current + step⌋, не более 100 |
| `hasEnoughMaterial(remaining, weight)` | остаток, вес | remaining ≥ weight |
| `remainingAfterPrint(remaining, weight)` | остаток, вес | remaining − weight, иначе IllegalStateException |
| `stockLevel(grams)` | остаток | CRITICAL < 200 ≤ LOW < 500 ≤ OK |
| `copiesPossible(remaining, weight)` | остаток, вес | remaining / weight (0, если вес ≤ 0) |
| `materialCost(weight, pricePerKg)` | вес, цена за кг | вес·цена/1000, до копеек |

## Ожидаемые ошибки

| № | Тип | Где | Описание | Как проявляется | Как исправлено / предотвращено |
|---|---|---|---|---|---|
| 1 | Синтаксическая | `simulationDurationSec` | пропущена `;` / несовпадение типов `long` → `int` без приведения | ошибка компиляции «incompatible types: possible lossy conversion» | явное приведение `(int)` после `Math.min/Math.max` |
| 2 | Синтаксическая | `formatDuration` | использование необъявленной переменной `sec` вместо параметра `seconds` | «cannot find symbol» | единое имя параметра, проверка IDE до запуска |
| 3 | Логическая | `stockLevel` | сравнение `<=` вместо `<` на границах 200/500 | 200 г считается «критическим» | граничные тесты `stockLevel(199/200/499/500)` |
| 4 | Логическая | `simulationDurationSec` | целочисленное деление `weight / speed * 60` теряет точность | для 100 г и 200 мм/с получалось 0 → 10 с вместо 30 с | порядок операций `weight*60/speed`, тест `durationIsWeightTimes60DividedBySpeed` |
| 5 | Логическая | `nextProgress` | прогресс мог стать 101–104 % | нарушение CHECK (Progress 0..100) в БД | `Math.min(100, …)`, тест `progressStepAndNextProgress` |
| 6 | Времени выполнения | `simulationDurationSec` | скорость принтера 0 → `ArithmeticException: / by zero` | аварийное завершение обработчика | `Math.max(speed, 1)`, тест `zeroSpeedDoesNotCauseDivisionByZero` |
| 7 | Времени выполнения | `progressStepPerSecond` | длительность 0 → бесконечный шаг | прогресс сразу 100 % | `IllegalArgumentException` с понятным сообщением |
| 8 | Времени выполнения | `remainingAfterPrint` | пластика меньше веса модели | отрицательный остаток → нарушение CHECK `remaininggrams >= 0` | `IllegalStateException("Недостаточно пластика…")` до обращения к БД |
| 9 | Времени выполнения | `simulationDurationSec` | переполнение `int` при огромном весе | отрицательная длительность | вычисление в `long` |
