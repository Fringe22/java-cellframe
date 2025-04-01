package net.cellframe.sdk.wallet;

public enum DAPWalletType {
    SIG_DIL("sig_dil"),
    SIG_FALCON("sig_falcon");

    private final String value;

    DAPWalletType(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public static DAPWalletType fromString(String text) {
        for (DAPWalletType type : DAPWalletType.values()) {
            if (type.value.equalsIgnoreCase(text)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unknown wallet type: " + text);
    }
} 