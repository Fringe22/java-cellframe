package CellframeSDK;

import CellframeSDK.DAPDatumTX;
import CellframeSDK.DAPWallet;
import CellframeSDK.DAPEncKey;

public class DAPSigner {
    public static void txSign(DAPDatumTX tx, DAPWallet wallet){
        try {
            DAPEncKey lEncKey = DAPEncKey.fromWallet(wallet);
            //wrapper_jni_dap_tx_add_sign(tx.getInternalPrt(), lEncKey.getInternalPtr());
        } catch (Exception ex){
            throw new RuntimeException(ex);
        }
    }
}
