package CellframeSDK;

import CellframeSDK.DAPWallet;

import java.lang.ref.Cleaner;

public class DAPEncKey{
    private long p_dap_enc_key = 0;
    private static final Cleaner CLEANER = Cleaner.create();

    private DAPEncKey(long ap_enc_key){
        p_dap_enc_key = ap_enc_key;
        CLEANER.register(this, new EncKeyRelease(this.p_dap_enc_key));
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

    static class EncKeyRelease implements Runnable {
        private long p_dap_enc_key;

        EncKeyRelease(long key) {
            this.p_dap_enc_key = key;
        }

        @Override
        public void run() {
            // wrapper_jni_dap_chain_enc_key_delete(this.p_dap_enc_key);
            this.p_dap_enc_key = 0;
        }
    }
}
