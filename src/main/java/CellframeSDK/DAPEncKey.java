package CellframeSDK;

import CellframeSDK.DAPWallet;

public class DAPEncKey{
    private long p_dap_enc_key = 0;

    private DAPEncKey(long ap_enc_key){
        p_dap_enc_key = ap_enc_key;
    }

    public long getInternalPtr(){return p_dap_enc_key;}

    public static DAPEncKey fromWallet(DAPWallet wallet){
        try {
            long lp_dap_enc_key = 0;//wrapper_jni_dap_enc_key_from_wallet()
            return new DAPEncKey(lp_dap_enc_key);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
