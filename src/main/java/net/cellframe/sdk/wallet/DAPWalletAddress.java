package net.cellframe.sdk.wallet;

import net.cellframe.sdk.utils.NativeLibraryLoader;
import java.lang.ref.Cleaner;
import java.io.File;
import net.cellframe.sdk.wallet.DAPNetID;
public class DAPWalletAddress implements AutoCloseable {
    private static final Cleaner cleaner = Cleaner.create();
    
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }

    private final long nativeHandle; 
    private final DAPNetID netId;
    private boolean isClosed;
    private final Cleaner.Cleanable cleanable;
    
    // Package-private constructor to be used by DAPWallet
    DAPWalletAddress(long nativeHandle, DAPNetID netId) {
        if (nativeHandle == 0) {
            throw new IllegalArgumentException("Invalid native handle");
        }
        this.nativeHandle = nativeHandle;
        this.isClosed = false;
        this.netId = netId;
        this.cleanable = cleaner.register(this, new NativeResourceCleaner(nativeHandle));
    }

    private static class NativeResourceCleaner implements Runnable {
        private final long nativeHandle;
        
        NativeResourceCleaner(long nativeHandle) {
            this.nativeHandle = nativeHandle;
        }
        
        @Override
        public void run() {
            if (nativeHandle != 0) {
                close(nativeHandle);
                System.out.println("DAPWalletAddress cleaned up by Cleaner");
            }
        }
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
            cleanable.clean();
            isClosed = true;
            System.out.println("DAPWalletAddress closed");
        }
    }
}