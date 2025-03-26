package CellframeSDK;

import CellframeSDK.DAPWallet;

import java.lang.ref.Cleaner;

public class DAPCert {
    private long p_dap_cert = 0;
    private static final Cleaner CLEANER = Cleaner.create();

    private DAPCert(long a_p_dap_cert){
        p_dap_cert=a_p_dap_cert;
        CLEANER.register(this, new CertRelease(this.p_dap_cert) );
    }

    public long getCertInternalPtr(){
        return p_dap_cert;
    }

    public static DAPCert fromWallet(DAPWallet wal){
        try {
            long lp_dap_cert = 0;//wrapper_jni_dap_cert_from_wallet()
            return new DAPCert(lp_dap_cert);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static DAPCert fromSeed(String seed){
        try {
            long lp_dap_cert = 0;//wrapper_jni_dap_cert_generate_from_seed()
            return new DAPCert(lp_dap_cert);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static class CertRelease implements Runnable {
        private long p_dap_cert;

        CertRelease(long cert) {
            this.p_dap_cert = cert;
        }

        @Override
        public void run() {
            // wrapper_jni_dap_chain_datum_cert_delete(this.p_dap_cert);
            this.p_dap_cert = 0;
        }
    }
}
