package net.cellframe.sdk.wallet;

import net.cellframe.sdk.utils.NativeLibraryLoader;
import net.cellframe.sdk.wallet.DAPWalletAddress;
import net.cellframe.sdk.crypto.DAPEncKey;
import java.lang.ref.Cleaner;

import java.io.File;
import java.nio.file.Path;

public class DAPWallet implements AutoCloseable {
    private static final Cleaner cleaner = Cleaner.create();
    
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }

    private final long nativeHandle; 
    private boolean isClosed;
    private final Cleaner.Cleanable cleanable;
    
    // Native method declarations
    private static native long openFile(String fileName, String password, int[] outStat);
    private static native void close(long walletPtr);
    private static native int getCertsNumber(long walletPtr);
    private static native long getAddress(long walletPtr, long netId);
    private static native long createNative(String path, String name, String seed, String signType, String password, boolean sha2, boolean useVersion0);
    private static native long getEncKey(long walletPtr);
    
    private DAPWallet(long nativeHandle) {
        this.nativeHandle = nativeHandle;
        this.isClosed = false;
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


    public DAPWalletAddress getAddress(DAPNetID netId) {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        long addressHandle = getAddress(nativeHandle, netId.getNativeNetId());
        if (addressHandle == 0) {
            throw new RuntimeException("Failed to get wallet address for network ID: " + netId);
        }
        return new DAPWalletAddress(addressHandle, netId);
    }

    public int getCertsNumber() {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        return getCertsNumber(nativeHandle);
    }

    public DAPEncKey getEncKey() {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        long encKeyHandle = getEncKey(nativeHandle);
        if (encKeyHandle == 0) {
            throw new RuntimeException("Failed to get encryption key");
        }
        return DAPEncKey.fromNativeHandle(encKeyHandle);
    }

    @Override
    public void close() {
        if (!isClosed) {
            cleanable.clean();
            isClosed = true;
        }
    }
}