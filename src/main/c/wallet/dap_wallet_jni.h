#ifndef DAP_WALLET_H
#define DAP_WALLET_H

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif

JNIEXPORT jlong JNICALL Java_cellframe_wallet_Wallet_openFile
  (JNIEnv *env, jclass clazz, jstring fileName, jstring password, jintArray outStat);

JNIEXPORT void JNICALL Java_cellframe_wallet_Wallet_close
  (JNIEnv *env, jclass clazz, jlong walletPtr);

JNIEXPORT jsize JNICALL Java_cellframe_wallet_Wallet_getCertsNumber
  (JNIEnv *env, jclass clazz, jlong walletPtr);

JNIEXPORT jlong JNICALL Java_cellframe_wallet_Wallet_getAddress
  (JNIEnv *env, jclass clazz, jlong walletPtr, jlong netId);

JNIEXPORT jlong JNICALL Java_cellframe_wallet_Wallet_createNative
  (JNIEnv *env, jclass clazz, jstring path, jstring name,  jstring signType, jstring seed, jstring password, jboolean useSha2, jboolean useVersion0);

JNIEXPORT jlong JNICALL Java_cellframe_wallet_Wallet_getEncKey
  (JNIEnv *env, jclass clazz, jlong walletPtr);

#ifdef __cplusplus
}
#endif

#endif // DAP_WALLET_H
