import static java.nio.charset.StandardCharsets.UTF_8;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Scanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CalculatorTest {
    // Сравниваем ответы программы без подсказок к вводу.
    private List<String> answers(String input) {
        var buffer = new ByteArrayOutputStream();
        try (var scanner = new Scanner(input);
             var out = new PrintStream(buffer, true, UTF_8)) {
            Calculator.runCalculator(scanner, out);
        }
        return buffer.toString(UTF_8).lines()
                .filter(line -> !line.startsWith("Введите ") && !line.startsWith("Команда "))
                .toList();
    }

    @ParameterizedTest
    @CsvSource({"2.5 + 3, 5.5", "2 - 7, -5.0", "-3 * 4, -12.0", "7 / 2, 3.5"})
    void arithmetic(String expression, String expected) {
        assertEquals(List.of("Результат: " + expected), answers(expression));
    }

    @Test
    void chainsOperations() {
        assertEquals(List.of("Результат: 5.0", "Результат: 20.0"), answers("2 + 3 * 4"));
    }

    @Test
    void keepsResultAfterDivisionByZero() {
        assertEquals(List.of("На ноль делить нельзя.", "Результат: 4.0"), answers("8 / 0 / 2"));
    }

    @Test
    void retriesInvalidInput() {
        assertEquals(List.of("Не удалось прочитать число: x", "Неизвестная операция: %",
                "Не удалось прочитать число: y", "Результат: 7.0"), answers("x 5 % + y 2"));
    }

    @Test
    void clearsPendingOperation() {
        assertEquals(List.of("Результат сброшен.", "Результат: 3.0"), answers("9 * c 1 + 2"));
    }

    @Test
    void retriesNonFiniteNumbers() {
        assertEquals(List.of("Нужно ввести конечное число.", "Результат: 5.0"), answers("NaN 2 + 3"));
    }

    @Test
    void stopsBeforeNextOperand() {
        assertEquals(List.of(), answers("4 + s 5"));
    }
}
