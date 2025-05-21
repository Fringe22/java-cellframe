#define LOG_TAG "DAPAddress"

#include "dap_chain_addr_jni.h"
#include "dap_chain_wallet.h"
#include "dap_common.h"
#include "dap_chain_net.h"
#include <string.h>
#include <stdio.h>

JNIEXPORT jstring JNICALL Java_cellframe_wallet_WalletAddress_toStringNative
  (JNIEnv *env, jobject obj, jlong addressPtr) {
    
    dap_chain_addr_t *addr = (dap_chain_addr_t *)addressPtr;
    const char *addr_str = dap_chain_addr_to_str(addr);
    jstring result = (*env)->NewStringUTF(env, addr_str);
    
    return result;
}

JNIEXPORT jlong JNICALL Java_cellframe_wallet_WalletAddress_fromEncKeyNative
  (JNIEnv *env, jobject obj, jlong encKeyPtr, jlong netId) {
    dap_enc_key_t *encKey = (dap_enc_key_t *)encKeyPtr;
    dap_chain_addr_t *addr = DAP_NEW(dap_chain_addr_t);
    dap_chain_net_id_t dapNetId = {.uint64 = netId};
    if (dap_chain_addr_fill_from_key(addr, encKey, dapNetId) == 0) {
        return (jlong)addr;
    }
    DAP_DELETE(addr);
    return 0;
}
