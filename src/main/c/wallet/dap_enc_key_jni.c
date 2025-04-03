
#define LOG_TAG "DAPEncKey"

#include "dap_enc_key_jni.h"
#include "dap_enc_key.h"
#include "dap_common.h"
#include "dap_chain_wallet.h"
#include <string.h>
#include <stdio.h>
#include "utils.h"

JNIEXPORT void JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_close
  (JNIEnv *env, jobject obj, jlong encKeyPtr) {
    if (!encKeyPtr) {
        return;
    }
    dap_enc_key_t *encKey = (dap_enc_key_t *)encKeyPtr;
    dap_enc_key_delete(encKey);
}

JNIEXPORT int JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_nativeGetType
  (JNIEnv *env, jobject obj, jlong encKeyPtr) {
    if (!encKeyPtr) {
        return -1;
    }
    dap_enc_key_t *encKey = (dap_enc_key_t *)encKeyPtr;
    return encKey->type;
}

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_createFromSeed
  (JNIEnv *env, jobject obj, jint signType, jstring seed) {
    if (!seed) {
        return 0;
    }
    const char *seedStr = (*env)->GetStringUTFChars(env, seed, NULL);
    if (!seedStr) {
        return 0;
    }

    uint8_t seedHash[32];
    if (!get_seed_hash(seedStr, NULL, false, seedHash)) {
        (*env)->ReleaseStringUTFChars(env, seed, seedStr);
        return 0;
    }   

    dap_enc_key_t *encKey = dap_enc_key_new_generate(signType, seedHash, sizeof(seedHash), NULL, 0, 0);
    (*env)->ReleaseStringUTFChars(env, seed, seedStr);
    return (jlong)encKey;
}
