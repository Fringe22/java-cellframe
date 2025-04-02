package net.cellframe.sdk.signer;

import net.cellframe.sdk.utils.NativeLibraryLoader;
import net.cellframe.sdk.datum.DAPDatumTx;
import net.cellframe.sdk.crypto.DAPEncKey;
public class DAPSigner {
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }
    
    private final DAPEncKey encKey;
    public DAPSigner(DAPEncKey encKey) {
        this.encKey = encKey;
    }
    
    private static native long signDatumTx(long datumptr, long enckeyptr, int[] outerr);
    
    public DAPDatumTx signDatumTx(DAPDatumTx datumTx) {
        int[] outerr = new int[1];
        long result = signDatumTx(datumTx.getNativeHandle(), encKey.getNativeHandle(), outerr);
        if (result == 0) {
            throw new RuntimeException("Failed to sign datum tx, error code: " + outerr[0]);
        }
        return DAPDatumTx.fromNativeHandle(result);
    }
}