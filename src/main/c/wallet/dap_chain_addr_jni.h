#ifndef DAP_CHAIN_ADDR_H
#define DAP_CHAIN_ADDR_H

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif
// JNI wrapper for dap_chain_addr_to_str
JNIEXPORT jstring JNICALL Java_net_cellframe_sdk_wallet_DAPWalletAddress_toStringNative
  (JNIEnv *env, jobject obj, jlong addressPtr);

#ifdef __cplusplus
}
#endif

#endif // DAP_WALLET_H