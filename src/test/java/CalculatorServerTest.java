import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class CalculatorServerTest {
    @Test
    void calculatesFraction() {
        assertEquals(2.5, CalculatorServer.evaluate("""
                {"a": 5, "operation": "/", "b": 2}
                """));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "{}", "[]",
            "{\"a\":2,\"b\":3}",
            "{\"a\":2,\"operation\":\"/\",\"b\":0}",
            "{\"a\":2,\"operation\":\"%\",\"b\":1}",
            "{\"a\":1e308,\"operation\":\"*\",\"b\":10}"})
    void rejectsInvalidInput(String input) {
        assertThrows(IllegalArgumentException.class, () -> CalculatorServer.evaluate(input));
    }
}
