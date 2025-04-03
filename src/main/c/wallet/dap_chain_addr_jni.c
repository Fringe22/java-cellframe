#define LOG_TAG "DAPAddress"

#include "dap_chain_addr_jni.h"
#include "dap_chain_wallet.h"
#include "dap_common.h"
#include "dap_chain_net.h"
#include <string.h>
#include <stdio.h>

JNIEXPORT jstring JNICALL Java_net_cellframe_sdk_wallet_DAPWalletAddress_toStringNative
  (JNIEnv *env, jobject obj, jlong addressPtr) {
    dap_chain_addr_t *addr = (dap_chain_addr_t *)addressPtr;
    const char *addr_str = dap_chain_addr_to_str(addr);
    jstring result = (*env)->NewStringUTF(env, addr_str);
    DAP_DELETE(addr_str);
    return result;
}
