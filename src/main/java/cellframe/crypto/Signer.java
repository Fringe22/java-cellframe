package cellframe.crypto;

import cellframe.crypto.EncKey;
import cellframe.datum.Tx;
import cellframe.utils.NativeLibraryLoader;
public class Signer {
    static {
        NativeLibraryLoader.loadNativeLibraries();
    }
    
    private final EncKey encKey;
    public Signer(EncKey encKey) {
        this.encKey = encKey;
    }
    
    private static native long signDatumTx(long datumptr, long enckeyptr, int[] outerr);
    
    public Tx signDatumTx(Tx datumTx) {
        int[] outerr = new int[1];
        long result = signDatumTx(datumTx.getNativeHandle(), encKey.getNativeHandle(), outerr);
        if (result == 0) {
            throw new RuntimeException("Failed to sign datum tx, error code: " + outerr[0]);
        }
        return Tx.fromNativeHandle(result);
    }
}