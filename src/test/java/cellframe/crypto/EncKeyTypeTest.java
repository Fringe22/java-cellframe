package cellframe.crypto;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.EnumSource;
import cellframe.BaseTest;
import cellframe.crypto.EncKey.EncKeyType;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for EncKeyType enum.
 * Tests all cryptographic algorithm types and their properties.
 */
@DisplayName("EncKeyType Tests")
class EncKeyTypeTest extends BaseTest {

    @Test
    @DisplayName("Should have valid signature algorithms")
    void shouldHaveValidSignatureAlgorithms() {
        // Test critical signature algorithms
        assertThat(EncKeyType.SIG_DILITHIUM.getValue()).isEqualTo("sig_dilithium");
        assertThat(EncKeyType.SIG_FALCON.getValue()).isEqualTo("sig_falcon");
        assertThat(EncKeyType.SIG_ECDSA.getValue()).isEqualTo("sig_ecdsa");
        
        assertThat(EncKeyType.SIG_DILITHIUM.getCode()).isEqualTo(21);
        assertThat(EncKeyType.SIG_FALCON.getCode()).isEqualTo(24);
        assertThat(EncKeyType.SIG_ECDSA.getCode()).isEqualTo(26);
    }

    @Test
    @DisplayName("Should parse valid string values correctly")
    void shouldParseValidStringValues() {
        assertThat(EncKeyType.fromString("sig_dilithium")).isEqualTo(EncKeyType.SIG_DILITHIUM);
        assertThat(EncKeyType.fromString("sig_falcon")).isEqualTo(EncKeyType.SIG_FALCON);
        assertThat(EncKeyType.fromString("sig_ecdsa")).isEqualTo(EncKeyType.SIG_ECDSA);
        assertThat(EncKeyType.fromString("invalid")).isEqualTo(EncKeyType.INVALID);
    }

    @Test
    @DisplayName("Should throw exception for invalid string values")
    void shouldThrowExceptionForInvalidStringValues() {
        assertThatThrownBy(() -> EncKeyType.fromString("unknown_algorithm"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unknown encryption key type: unknown_algorithm");
    }
}
