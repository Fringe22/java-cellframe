#ifndef DAP_CHAIN_ADDR_H
#define DAP_CHAIN_ADDR_H

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT void JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_close
  (JNIEnv *env, jobject obj, jlong encKeyPtr);

JNIEXPORT int JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_nativeGetType
  (JNIEnv *env, jobject obj, jlong encKeyPtr);

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_createFromSeed
  (JNIEnv *env, jobject obj, jint signType, jstring seed);

#ifdef __cplusplus
}
#endif

#endif // DAP_WALLET_H