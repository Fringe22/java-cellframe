#include "dap_signer_jni.h"
#include "dap_common.h"
#include "dap_enc_key.h"
#include "dap_chain_wallet.h"
#include "dap_chain_net.h"
#include "dap_chain_datum_tx.h"

#define LOG_TAG "DAPSigner"

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_signer_DAPSigner_signDatumTx
  (JNIEnv *env, jobject obj, jlong datumPtr, jlong encKeyPtr, jintArray outerr) {
    dap_chain_datum_tx_t *datum = (dap_chain_datum_tx_t *)datumPtr;
    dap_enc_key_t *encKey = (dap_enc_key_t *)encKeyPtr;
    
    if (!datum || !encKey) {
        int res = -1;
        log_it(L_ERROR, "Invalid datum or encKey pointers");
        (*env)->SetIntArrayRegion(env, outerr, 0, 1, &res);
        return 0;
    }
    dap_chain_datum_tx_t *l_tx = DAP_DUP_SIZE(datum, dap_chain_datum_tx_get_size(datum));
    
    int res = dap_chain_datum_tx_add_sign_item(&l_tx, encKey);
    
    if (res != 1) {
        log_it(L_ERROR, "Failed to add sign item to datum tx, error: %d", res);
        (*env)->SetIntArrayRegion(env, outerr, 0, 1, &res);
        DAP_DELETE(l_tx);
        return 0;
    }
    
    return (jlong)l_tx; // Return the signed transaction, not the original
}