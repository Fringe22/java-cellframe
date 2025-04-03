package net.cellframe.sdk.wallet;
import net.cellframe.sdk.utils.Helpers;

public class DAPNetID {
    private long netId;

    public DAPNetID(String netIdHex) {
        this.netId = Helpers.netIdHexToLong(netId);
    }

    public DAPNetID(long netId) {
        this.netId = netId;
    }

    public long getNativeNetId() {
        return netId;
    }
}