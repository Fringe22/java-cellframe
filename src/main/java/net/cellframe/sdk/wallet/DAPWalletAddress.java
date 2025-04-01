package net.cellframe.sdk.wallet;

import net.cellframe.sdk.utils.NativeLibraryLoader;
import java.io.File;

public class DAPWalletAddress implements AutoCloseable {
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }

    private long nativeHandle; 
    private boolean isClosed;
    
    // Package-private constructor to be used by DAPWallet
    DAPWalletAddress(long nativeHandle) {
        if (nativeHandle == 0) {
            throw new IllegalArgumentException("Invalid native handle");
        }
        this.nativeHandle = nativeHandle;
        this.isClosed = false;
    }

    // Native method declarations
    private static native void close(long addressPtr);
    private static native String toStringNative(long addressPtr);

    public String toString() {
        return toStringNative(nativeHandle);
    }

    @Override
    public void close() {
        if (!isClosed) {
            close(nativeHandle);
            nativeHandle = 0;
            isClosed = true;
            System.out.println("DAPWalletAddress closed");
        }
    }
    
    @Override
    protected void finalize() throws Throwable {
        close();
        System.out.println("DAPWalletAddress finalized");
        super.finalize();
    }
}