package net.cellframe.sdk.wallet;
import net.cellframe.sdk.utils.Helpers;

public class DAPNetID {
    private long netId;

    public DAPNetID(String netIdHex) {
        this.netId = Helpers.netIdHexToLong(netIdHex);
    }

    public DAPNetID(long netId) {
        this.netId = netId;
    }

    public static DAPNetID fromHex(String netIdHex) {
        return new DAPNetID(netIdHex);
    }

    public static DAPNetID fromLong(long netId) {
        return new DAPNetID(netId);
    }

    public long getNativeNetId() {
        return netId;
    }
}