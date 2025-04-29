#ifndef DAP_SIGNER_H
#define DAP_SIGNER_H

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT jlong JNICALL Java_cellframe_crypto_Signer_signDatumTx
  (JNIEnv *env, jobject obj, jlong datumPtr, jlong encKeyPtr, jintArray outerr);

#ifdef __cplusplus
}
#endif

#endif // DAP_WALLET_H