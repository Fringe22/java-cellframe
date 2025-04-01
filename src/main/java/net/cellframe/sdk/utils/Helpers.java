package net.cellframe.sdk.utils;

public class Helpers {
    public static long netIdHexToLong(String netId) {
        return Long.parseLong(netId.replace("0x", ""), 16);
    }
}