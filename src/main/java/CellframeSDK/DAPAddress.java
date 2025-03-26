package CellframeSDK;

public class DAPAddress{
    private final long netId;
    private final String sigType;
    private final byte version;
    private final DAPHashFast addrHash;
    private DAPHashFast checkSum;

    private DAPAddress(long _netId, String _sigType, byte _version, DAPHashFast _pkeyHash){
        netId = _netId;
        sigType = _sigType;
        version = _version;
        addrHash = _pkeyHash;
    }

    public static DAPAddress fromWallet(DAPWallet wallet, long netId){
        try{
            return new DAPAddress(0, "sig_dil", (byte)0, DAPHashFast.getFromByteArray(new byte[32]));// wrapper_jni_dap_wallet_address();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public long getNetId(){return netId;}
    public String getSigType(){return sigType;}
    public byte getVersion() {return version;}
    public DAPHashFast getAddrHash() {return addrHash;}
}
