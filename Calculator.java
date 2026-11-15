import java.util.Set;
import java.util.Scanner;

public class Calculator {
    private static final Set<String> OPERATIONS = Set.of("+", "-", "*", "/");

    public static void main(String[] args) {
        try (Scanner scanner = new Scanner(System.in)) {
            runCalculator(scanner);
        }
    }

    private static void runCalculator(Scanner scanner) {
        double result = 0;
        boolean hasResult = false;
        String operation = null;

        System.out.println("Команда C сбрасывает результат, S завершает работу.");
        while (true) {
            if (!hasResult) {
                System.out.println("Введите первое число.");
            } else if (operation == null) {
                System.out.println("Введите операцию (+, -, *, /).");
            } else {
                System.out.println("Введите второе число.");
            }

            if (!scanner.hasNext()) {
                return;
            }
            String input = scanner.next();
            if (input.equalsIgnoreCase("S")) {
                return;
            }
            if (input.equalsIgnoreCase("C")) {
                result = 0;
                hasResult = false;
                operation = null;
                System.out.println("Результат сброшен.");
                continue;
            }

            if (hasResult && operation == null) {
                if (OPERATIONS.contains(input)) {
                    operation = input;
                } else {
                    System.out.println("Неизвестная операция: " + input);
                }
                continue;
            }

            double operand;
            try {
                operand = Double.parseDouble(input);
            } catch (NumberFormatException exception) {
                System.out.println("Не удалось прочитать число: " + input);
                continue;
            }

            if (!hasResult) {
                result = operand;
                hasResult = true;
                continue;
            }
            if (operation.equals("/") && operand == 0) {
                System.out.println("На ноль делить нельзя.");
            } else {
                result = calculate(result, operation, operand);
                System.out.println("Результат: " + result);
            }
            operation = null;
        }
    }

    private static double calculate(double result, String operation, double operand) {
        return switch (operation) {
            case "+" -> result + operand;
            case "-" -> result - operand;
            case "*" -> result * operand;
            case "/" -> result / operand;
            default -> throw new IllegalArgumentException("Неизвестная операция: " + operation);
        };
    }
}
