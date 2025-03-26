package CellframeSDK;

public class DAPHashFast{
    static int DAP_HASH_FAST_SIZE = 32;
    private byte[] rawHash = {};

    private DAPHashFast(byte[] hash){
        if (hash.length != DAP_HASH_FAST_SIZE){
            throw new RuntimeException ("Wrong hash array length.");
        }

        rawHash = new byte[DAP_HASH_FAST_SIZE];
        System.arraycopy(hash, 0, rawHash, 0, DAP_HASH_FAST_SIZE);
    }

    public byte[] toByteArray(){
        return rawHash;
    }

    public static DAPHashFast getDataHash(byte[] data /*?????*/){
        try {
            return new DAPHashFast(new byte[32]); // wrapper_jni_dap_hash_fast();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public static DAPHashFast getFromByteArray(byte[] rawHash){
        try {
            return new DAPHashFast(rawHash);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public String toString(){
        try {
            String output = "";//wrapper_jni_dap_hash_fast_to_str()
            return output;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

}
