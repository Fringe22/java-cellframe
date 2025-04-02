package net.cellframe.sdk.wallet;

import net.cellframe.sdk.utils.NativeLibraryLoader;
import net.cellframe.sdk.wallet.DAPWalletAddress;
import java.io.File;
import java.nio.file.Path;

public class DAPWallet implements AutoCloseable {
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }

    private long nativeHandle; 
    private boolean isClosed;
    
    // Native method declarations
    private static native long openFile(String fileName, String password, int[] outStat);
    private static native void close(long walletPtr);
    private static native int getCertsNumber(long walletPtr);
    private static native long getAddress(long walletPtr, long netId);
    private static native long createNative(String path, String name, String seed, String signType, String password, boolean sha2, boolean useVersion0);

    private DAPWallet(long nativeHandle) {
        this.nativeHandle = nativeHandle;
        this.isClosed = false;
    }

    public static DAPWallet fromFile(File file) {
        return fromFile(file, null);
    }

    public static DAPWallet fromFile(File file, String password) {
        int[] outStat = new int[1];
        long handle = openFile(file.getAbsolutePath(), password, outStat);
        
        if (handle == 0) {
            throw new RuntimeException("Failed to open wallet file: " + file.getAbsolutePath() + " " + outStat[0]);
        }
        
        return new DAPWallet(handle);
    }


    public static DAPWallet create(Path path, String name, DAPWalletType signType,  String seed, String password) // not supported for now, boolean useVersion0) {
    {
        long handle = createNative(path.toAbsolutePath().toString(), name, signType.getValue(), seed, password, false, false);
        
        if (handle == 0) {
            throw new RuntimeException("Failed to create wallet from seed ");
        }
        
        return new DAPWallet(handle);
    }

    public static DAPWallet create(Path path, String name, DAPWalletType signType) {
        return create(path, name, signType, null, null);
    }

    public static DAPWallet create(Path path, String name, DAPWalletType signType, String password) {
        return create(path, name, signType, null, password);
    }


    public DAPWalletAddress getAddress(long netId) {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        long addressHandle = getAddress(nativeHandle, netId);
        if (addressHandle == 0) {
            throw new RuntimeException("Failed to get wallet address for network ID: " + netId);
        }
        return new DAPWalletAddress(addressHandle);
    }

    public int getCertsNumber() {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        return getCertsNumber(nativeHandle);
    }

    @Override
    public void close() {
        if (!isClosed) {
            close(nativeHandle);
            nativeHandle = 0;
            isClosed = true;
        }
    }
    
    @Override
    protected void finalize() throws Throwable {
        close();
        super.finalize();
    }
}