package cellframe.wallet;
import cellframe.utils.Helpers;

public class NetID {
    private long netId;

    public NetID(String netIdHex) {
        this.netId = Helpers.netIdHexToLong(netIdHex);
    }

    public NetID(long netId) {
        this.netId = netId;
    }

    public static NetID fromHex(String netIdHex) {
        return new NetID(netIdHex);
    }

    public static NetID fromLong(long netId) {
        return new NetID(netId);
    }

    public long getNativeNetId() {
        return netId;
    }
}