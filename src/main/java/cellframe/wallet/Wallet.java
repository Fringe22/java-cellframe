package cellframe.wallet;

import java.lang.ref.Cleaner;

import java.io.File;
import java.nio.file.Path;

import cellframe.crypto.EncKey;
import cellframe.utils.NativeLibraryLoader;
import cellframe.wallet.WalletAddress;

public class Wallet {
    
    public static enum WalletType {
        SIG_DIL("sig_dil"),
        SIG_FALCON("sig_falcon");
    
        private final String value;
    
        WalletType(String value) {
            this.value = value;
        }
    
        public String getValue() {
            return value;
        }
    
        public static WalletType fromString(String text) {
            for (WalletType type : WalletType.values()) {
                if (type.value.equalsIgnoreCase(text)) {
                    return type;
                }
            }
            throw new IllegalArgumentException("Unknown wallet type: " + text);
        }
    } 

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
    
    private Wallet(long nativeHandle) {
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

    public static Wallet fromFile(File file) {
        return fromFile(file, null);
    }

    public static Wallet fromFile(File file, String password) {
        int[] outStat = new int[1];
        long handle = openFile(file.getAbsolutePath(), password, outStat);
        
        if (handle == 0) {
            throw new RuntimeException("Failed to open wallet file: " + file.getAbsolutePath() + " " + outStat[0]);
        }
        
        return new Wallet(handle);
    }


    public static Wallet create(Path path, String name, WalletType signType, String password, String seed) // not supported for now, boolean useVersion0) {
    {
        long handle = createNative(path.toAbsolutePath().toString(), name, signType.getValue(), seed, password, false, false);
        
        if (handle == 0) {
            throw new RuntimeException("Failed to create wallet from seed ");
        }
        
        return new Wallet(handle);
    }

    public static Wallet create(Path path, String name, WalletType signType) {
        return create(path, name, signType, null, null);
    }

    public static Wallet create(Path path, String name, WalletType signType, String password) {
        return create(path, name, signType, null, password);
    }


    public WalletAddress getAddress(NetID netId) {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        long addressHandle = getAddress(nativeHandle, netId.getNativeNetId());
        if (addressHandle == 0) {
            throw new RuntimeException("Failed to get wallet address for network ID: " + netId);
        }
        return new WalletAddress(addressHandle, netId);
    }

    public int getCertsNumber() {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        return getCertsNumber(nativeHandle);
    }

    public EncKey getEncKey() {
        if (isClosed) {
            throw new IllegalStateException("Wallet is closed");
        }
        long encKeyHandle = getEncKey(nativeHandle);
        if (encKeyHandle == 0) {
            throw new RuntimeException("Failed to get encryption key");
        }
        return EncKey.fromNativeHandle(encKeyHandle);
    }

}