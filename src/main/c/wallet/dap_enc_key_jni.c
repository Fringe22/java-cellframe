#include "dap_enc_key_jni.h"
#include "dap_enc_key.h"
#include "dap_common.h"
#include "dap_chain_wallet.h"
#include <string.h>
#include <stdio.h>
#include "utils.h"
#define LOG_TAG "DAPEncKey "

JNIEXPORT void JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_close
  (JNIEnv *env, jobject obj, jlong encKeyPtr) {
    if (!encKeyPtr) {
        log_it(L_ERROR, "Invalid encKey pointer in close");
        return;
    }
    dap_enc_key_t *encKey = (dap_enc_key_t *)encKeyPtr;
    dap_enc_key_delete(encKey);
}

JNIEXPORT int JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_nativeGetType
  (JNIEnv *env, jobject obj, jlong encKeyPtr) {
    if (!encKeyPtr) {
        log_it(L_ERROR, "Invalid encKey pointer in nativeGetType");
        return -1;
    }
    dap_enc_key_t *encKey = (dap_enc_key_t *)encKeyPtr;
    return encKey->type;
}

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_crypto_DAPEncKey_createFromSeed
  (JNIEnv *env, jobject obj, jint signType, jstring seed) {
    if (!seed) {
        log_it(L_ERROR, "Invalid seed in createFromSeed");
        return 0;
    }
    const char *seedStr = (*env)->GetStringUTFChars(env, seed, NULL);
    if (!seedStr) {
        log_it(L_ERROR, "Failed to get seed string");
        return 0;
    }

    uint8_t seedHash[32];
    if (!get_seed_hash(seedStr, NULL, false, seedHash)) {
        log_it(L_ERROR, "Failed to get seed hash");
        (*env)->ReleaseStringUTFChars(env, seed, seedStr);
        return 0;
    }   

    dap_enc_key_t *encKey = dap_enc_key_new_generate(signType, seedHash, sizeof(seedHash), NULL, 0, 0);
    (*env)->ReleaseStringUTFChars(env, seed, seedStr);
    return (jlong)encKey;
}
