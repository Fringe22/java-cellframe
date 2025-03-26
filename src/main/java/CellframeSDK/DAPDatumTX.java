package CellframeSDK;

public class DAPDatumTX {
    private long p_dap_datum_tx = 0;

    private DAPDatumTX(long ap_tx){
        p_dap_datum_tx = ap_tx;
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
}
