package CellframeSDK;

import java.lang.ref.Cleaner;

public class DAPDatumTX {
    private long p_dap_datum_tx = 0;
    private static final Cleaner CLEANER = Cleaner.create();

    private DAPDatumTX(long ap_tx){
        p_dap_datum_tx = ap_tx;
        CLEANER.register(this, new TxRelease(this.p_dap_datum_tx) );
    }

    public long getInternalPtr(){return p_dap_datum_tx;}

    public static DAPDatumTX fromJSON(String in_tx_json){
        try {
            long l_tx = 0;// wrapper_jni_dap_chain_net_datum_tx_from_json();
            return new DAPDatumTX(l_tx);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public String toJSON(){
        try {
            String l_tx_tson = "";// wrapper_jni_dap_chain_net_datum_tx_to_json();
            return l_tx_tson;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    static class TxRelease implements Runnable {
        private long p_dap_tx;

        TxRelease(long tx) {
            this.p_dap_tx = tx;
        }

        @Override
        public void run() {
            // wrapper_jni_dap_chain_datum_tx_delete(this.p_dap_tx);
            this.p_dap_tx = 0;
        }
    }
}
