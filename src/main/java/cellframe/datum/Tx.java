package cellframe.datum;

import java.lang.ref.Cleaner;

import cellframe.utils.NativeLibraryLoader;

public class Tx  {
    private static final Cleaner cleaner = Cleaner.create();
    
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }

    private final long nativeHandle; 
    private boolean isClosed;
    private final Cleaner.Cleanable cleanable;
    
    // Constructor that takes a factory marker interface as authorization
    Tx(long nativeHandle) {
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

    public static Tx fromNativeHandle(long nativeHandle) {
        return new Tx(nativeHandle);
    }

    public long getNativeHandle() {
        return nativeHandle;
    }
   // Native method declarations
    private static native void close(long encKeyPtr);
    
    private static native String toJSON(long datumTxPtr, String [] outerr);
    private static native long fromJSON(String json, String [] outerr);

    public String toJson() {
        String [] outerr = new String[1];
        String res = toJSON(nativeHandle, outerr);
        if (res == null) {
            throw new RuntimeException(outerr[0]);
        }
        return res;
    }

    public static Tx fromJson(String json) {
        String [] outerr = new String[1];
        long res = fromJSON(json, outerr);
        if (res == 0) {
            throw new RuntimeException(outerr[0]);
        }
        return new Tx(res);
    }
 
}