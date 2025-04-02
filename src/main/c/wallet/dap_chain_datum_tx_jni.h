#ifndef DAP_CHAIN_DATUM_TX_H
#define DAP_CHAIN_DATUM_TX_H

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT void JNICALL Java_net_cellframe_sdk_datum_DAPDatumTx_close
  (JNIEnv *env, jobject obj, jlong nativeHandle);

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_datum_DAPDatumTx_fromJSON
  (JNIEnv *env, jobject obj, jstring json, jobjectArray outerr);

JNIEXPORT jstring JNICALL Java_net_cellframe_sdk_datum_DAPDatumTx_toJSON
  (JNIEnv *env, jobject obj, jlong nativeHandle, jobjectArray outerr);

#ifdef __cplusplus
}
#endif

#endif
