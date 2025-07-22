package cellframe.wallet;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import cellframe.BaseTest;
import cellframe.wallet.Wallet.WalletType;

import static org.assertj.core.api.Assertions.*;

/**
 * Unit tests for WalletType enum.
 * Tests supported wallet signature types.
 */
@DisplayName("WalletType Tests")
class WalletTypeTest extends BaseTest {

    @Test
    @DisplayName("Should have correct enum values")
    void shouldHaveCorrectEnumValues() {
        WalletType[] values = WalletType.values();
        
        assertThat(values).hasSize(2);
        assertThat(values).contains(WalletType.SIG_DIL, WalletType.SIG_FALCON);
    }

    @Test
    @DisplayName("Should have correct string values")
    void shouldHaveCorrectStringValues() {
        assertThat(WalletType.SIG_DIL.getValue()).isEqualTo("sig_dil");
        assertThat(WalletType.SIG_FALCON.getValue()).isEqualTo("sig_falcon");
    }

    @Test
    @DisplayName("Should parse valid string values correctly")
    void shouldParseValidStringValues() {
        assertThat(WalletType.fromString("sig_dil")).isEqualTo(WalletType.SIG_DIL);
        assertThat(WalletType.fromString("sig_falcon")).isEqualTo(WalletType.SIG_FALCON);
    }

    @Test
    @DisplayName("Should handle case-insensitive parsing")
    void shouldHandleCaseInsensitiveParsing() {
        assertThat(WalletType.fromString("SIG_DIL")).isEqualTo(WalletType.SIG_DIL);
        assertThat(WalletType.fromString("Sig_Falcon")).isEqualTo(WalletType.SIG_FALCON);
    }

    @Test
    @DisplayName("Should throw exception for invalid string values")
    void shouldThrowExceptionForInvalidStringValues() {
        assertThatThrownBy(() -> WalletType.fromString("unknown_type"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Unknown wallet type: unknown_type");
    }

    @ParameterizedTest
    @ValueSource(strings = {"sig_dil", "sig_falcon"})
    @DisplayName("Should round-trip parse known values")
    void shouldRoundTripParseKnownValues(String value) {
        WalletType parsed = WalletType.fromString(value);
        assertThat(parsed.getValue()).isEqualToIgnoringCase(value);
    }
}
