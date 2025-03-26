package CellframeSDK;

import CellframeSDK.DAPAddress;
import CellframeSDK.DAPCert;
import java.lang.ref.Cleaner;

public class DAPWallet{
    private long p_dap_wallet = 0;
    private static final Cleaner CLEANER = Cleaner.create();

    private DAPWallet(long ap_wallet) {
        this.p_dap_wallet = ap_wallet;
        CLEANER.register(this, new WalletClose(this.p_dap_wallet) );
    }

    public long getWalletInternalPtr() {
        return p_dap_wallet;
    }

    public static DAPWallet fromSeed(String Seed, String sigType) {
        long p_dap_wallet = 0;

        try {
            // p_dap_wallet = wrapper_jni_dap_wallet_create()
            return new DAPWallet(p_dap_wallet);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static DAPWallet fromFile(java.io.File File) {
        long p_dap_wallet = 0;

        try {
            // p_dap_wallet = wrapper_jni_dap_wallet_open()
            return new DAPWallet(p_dap_wallet);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public DAPAddress getAdress(long netId) {
        try {
            return DAPAddress.fromWallet(this, netId);/*wrapper_jni_dap_chain_wallet_get_addr(this.p_dap_wallet, netId)*/
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public DAPCert getCert() {
        try {
            return DAPCert.fromWallet(this);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static class WalletClose implements Runnable {
        private long p_dap_wallet;

        WalletClose(long wal) {
            this.p_dap_wallet = wal;
        }

        @Override
        public void run() {
            // wrapper_jni_dap_wallet_close(this.p_dap_wallet);
            this.p_dap_wallet = 0;
        }
    }

}