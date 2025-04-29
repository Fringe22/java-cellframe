#ifndef DAP_CHAIN_ADDR_H
#define DAP_CHAIN_ADDR_H

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT void JNICALL Java_cellframe_crypto_EncKey_close
  (JNIEnv *env, jobject obj, jlong encKeyPtr);

JNIEXPORT int JNICALL Java_cellframe_crypto_EncKey_nativeGetType
  (JNIEnv *env, jobject obj, jlong encKeyPtr);

JNIEXPORT jlong JNICALL Java_cellframe_crypto_EncKey_createFromSeed
  (JNIEnv *env, jobject obj, jint signType, jstring seed);

#ifdef __cplusplus
}
#endif

#endif // DAP_WALLET_H