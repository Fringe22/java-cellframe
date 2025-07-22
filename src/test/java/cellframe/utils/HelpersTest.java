package cellframe.utils;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.CsvSource;
import cellframe.BaseTest;
import io.qameta.allure.*;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for Helpers utility class.
 * Tests hexadecimal to long conversion functionality.
 */
@Epic("Core Utilities")
@Feature("Helpers")
@DisplayName("Helpers Tests")
class HelpersTest extends BaseTest {

    @Test
    @DisplayName("Should convert valid hex string with 0x prefix")
    void shouldConvertValidHexStringWithPrefix() {
        assertThat(Helpers.netIdHexToLong("0x1")).isEqualTo(1L);
        assertThat(Helpers.netIdHexToLong("0x10")).isEqualTo(16L);
        assertThat(Helpers.netIdHexToLong("0xFF")).isEqualTo(255L);
        assertThat(Helpers.netIdHexToLong("0x1000")).isEqualTo(4096L);
    }

    @Test
    @DisplayName("Should convert valid hex string without 0x prefix")
    void shouldConvertValidHexStringWithoutPrefix() {
        assertThat(Helpers.netIdHexToLong("1")).isEqualTo(1L);
        assertThat(Helpers.netIdHexToLong("10")).isEqualTo(16L);
        assertThat(Helpers.netIdHexToLong("FF")).isEqualTo(255L);
        assertThat(Helpers.netIdHexToLong("1000")).isEqualTo(4096L);
    }

    @ParameterizedTest
    @CsvSource({
        "0x0, 0",
        "0x1, 1", 
        "0xA, 10",
        "0xF, 15",
        "0x10, 16",
        "0xFF, 255",
        "0x100, 256",
        "0x1000, 4096",
        "0xABCD, 43981",
        "0xDEADBEEF, 3735928559"
    })
    @DisplayName("Should convert various hex values correctly")
    void shouldConvertVariousHexValuesCorrectly(String hexInput, long expected) {
        assertThat(Helpers.netIdHexToLong(hexInput)).isEqualTo(expected);
    }

    @Test
    @DisplayName("Should handle case-insensitive hex strings")
    void shouldHandleCaseInsensitiveHexStrings() {
        assertThat(Helpers.netIdHexToLong("0xabc")).isEqualTo(2748L);
        assertThat(Helpers.netIdHexToLong("0xABC")).isEqualTo(2748L);
        assertThat(Helpers.netIdHexToLong("0xAbC")).isEqualTo(2748L);
    }

    @Test
    @DisplayName("Should handle maximum long values")
    void shouldHandleMaximumLongValues() {
        // Test with maximum positive long value in hex
        String maxLongHex = "0x7FFFFFFFFFFFFFFF";
        assertThat(Helpers.netIdHexToLong(maxLongHex)).isEqualTo(Long.MAX_VALUE);
    }

    @Test
    @DisplayName("Should throw NumberFormatException for invalid hex strings")
    void shouldThrowNumberFormatExceptionForInvalidHexStrings() {
        assertThatThrownBy(() -> Helpers.netIdHexToLong("0xG"))
            .isInstanceOf(NumberFormatException.class);
            
        assertThatThrownBy(() -> Helpers.netIdHexToLong("0xZZ"))
            .isInstanceOf(NumberFormatException.class);
            
        assertThatThrownBy(() -> Helpers.netIdHexToLong("invalid"))
            .isInstanceOf(NumberFormatException.class);
    }

    @Test
    @DisplayName("Should throw exception for null input")
    void shouldThrowExceptionForNullInput() {
        assertThatThrownBy(() -> Helpers.netIdHexToLong(null))
            .isInstanceOf(NullPointerException.class);
    }

    @Test
    @DisplayName("Should throw exception for empty string")
    void shouldThrowExceptionForEmptyString() {
        assertThatThrownBy(() -> Helpers.netIdHexToLong(""))
            .isInstanceOf(NumberFormatException.class);
            
        assertThatThrownBy(() -> Helpers.netIdHexToLong("0x"))
            .isInstanceOf(NumberFormatException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0x", "x", "0X", " 0x1", "0x1 ", "  ", "xyz"})
    @DisplayName("Should handle edge cases and invalid formats")
    void shouldHandleEdgeCasesAndInvalidFormats(String invalidInput) {
        assertThatThrownBy(() -> Helpers.netIdHexToLong(invalidInput))
            .isInstanceOf(NumberFormatException.class);
    }
}
