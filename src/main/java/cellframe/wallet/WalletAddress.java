package cellframe.wallet;

import java.lang.ref.Cleaner;

import cellframe.utils.NativeLibraryLoader;
import cellframe.wallet.NetID;
import cellframe.crypto.EncKey;

import java.io.File;
public class WalletAddress {
    private static final Cleaner cleaner = Cleaner.create();
    
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }

    private final long nativeHandle; 
    private final NetID netId;
    private boolean isClosed;
    private final Cleaner.Cleanable cleanable;
    
    // Package-private constructor to be used by DAPWallet
    WalletAddress(long nativeHandle, NetID netId) {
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
            }
        }
    }

    // Native method declarations
    private static native void close(long addressPtr);
    private static native String toStringNative(long addressPtr);

    public String toString() {
        return toStringNative(nativeHandle);
    }

    public static WalletAddress fromEncKey(EncKey encKey, NetID netId) {
        long nativeHandle = fromEncKeyNative(encKey.getNativeHandle(), netId.getNativeNetId());
        return new WalletAddress(nativeHandle, netId);
    }

    private static native long fromEncKeyNative(long encKeyPtr, long netId);
}