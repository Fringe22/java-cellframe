package net.cellframe.sdk.crypto;

import net.cellframe.sdk.utils.NativeLibraryLoader;
import java.lang.ref.Cleaner;

public class DAPEncKey implements AutoCloseable {
    private static final Cleaner cleaner = Cleaner.create();
    
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }

    private final long nativeHandle; 
    private boolean isClosed;
    private final Cleaner.Cleanable cleanable;
    
    // Constructor that takes a factory marker interface as authorization
    DAPEncKey(long nativeHandle) {
        if (nativeHandle == 0) {
            throw new IllegalArgumentException("Invalid native handle");
        }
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

    public static DAPEncKey fromNativeHandle(long nativeHandle) {
        return new DAPEncKey(nativeHandle);
    }

    public long getNativeHandle() {
        return nativeHandle;
    }

    public static DAPEncKey fromSeed(DAPEncKeyType signType, String seed) {
        long nativeHandle = createFromSeed(signType.getCode(), seed);
        return new DAPEncKey(nativeHandle);
    }
    // Native method declarations
    private static native void close(long encKeyPtr);
    private static native int nativeGetType(long encKeyPtr);
    private static native long createFromSeed(int signType, String seed);
    
    public DAPEncKeyType getType() {
        return DAPEncKeyType.fromCode(nativeGetType(nativeHandle));
    }
    
    @Override
    public void close() {
        if (!isClosed) {
            cleanable.clean();
            isClosed = true;
        }
    }
}