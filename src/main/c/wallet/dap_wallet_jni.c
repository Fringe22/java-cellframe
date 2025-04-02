#include <string.h>
#include <stdio.h>
#include <inttypes.h>

#include "dap_common.h"
#include "dap_config.h"
#include "dap_cert.h"
#include "dap_cert_file.h"
#include "dap_chain_wallet.h"
#include "dap_file_utils.h"
#include "json.h"
#include "dap_wallet_jni.h"
#include "dap_chain_wallet.h"
#include "dap_common.h"
#include "dap_chain_net.h"
#include "dap_sign.h"
#include "utils.h"
//#include "sha2.h"


#define LOG_TAG "DAPWallet"


JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_wallet_DAPWallet_openFile
  (JNIEnv *env, jclass clazz, jstring fileName, jstring password, jintArray outStat) {
    const char *fileNameStr = (*env)->GetStringUTFChars(env, fileName, NULL);
    const char *passwordStr = password ? (*env)->GetStringUTFChars(env, password, NULL) : NULL;
    unsigned int status = 0;

    log_it(L_DEBUG, "Attempting to open wallet file: %s", fileNameStr);
    
    FILE *f = fopen(fileNameStr, "r");
    if (f == NULL) {
        log_it(L_ERROR, "Cannot open wallet file (fopen check failed): %s, errno: %d", fileNameStr, errno);
        status = (unsigned int)-1;
        jint *outStatArr = (*env)->GetIntArrayElements(env, outStat, NULL);
        outStatArr[0] = (jint)status;
        (*env)->ReleaseIntArrayElements(env, outStat, outStatArr, 0);
        (*env)->ReleaseStringUTFChars(env, fileName, fileNameStr);
        if (password) {
            (*env)->ReleaseStringUTFChars(env, password, passwordStr);
        }
        return 0;
    }
    fclose(f);

    dap_chain_wallet_t *wallet = dap_chain_wallet_open_file(fileNameStr, passwordStr, &status);
    
    if (!wallet) {
        log_it(L_ERROR, "Failed to open wallet, status: %u", status);
    } else {
        log_it(L_DEBUG, "Successfully opened wallet");
    }

    (*env)->ReleaseStringUTFChars(env, fileName, fileNameStr);
    if (password) {
        (*env)->ReleaseStringUTFChars(env, password, passwordStr);
    }

    jint *outStatArr = (*env)->GetIntArrayElements(env, outStat, NULL);
    outStatArr[0] = (jint)status;
    (*env)->ReleaseIntArrayElements(env, outStat, outStatArr, 0);

    return (jlong)wallet;
}

JNIEXPORT void JNICALL Java_net_cellframe_sdk_wallet_DAPWallet_close
  (JNIEnv *env, jclass clazz, jlong walletPtr) {
    if (walletPtr) {
        log_it(L_DEBUG, "Closing wallet");
        dap_chain_wallet_close((dap_chain_wallet_t *)walletPtr);
    }
}

JNIEXPORT jsize JNICALL Java_net_cellframe_sdk_wallet_DAPWallet_getCertsNumber
  (JNIEnv *env, jclass clazz, jlong walletPtr) {
    if (!walletPtr) {
        log_it(L_ERROR, "Invalid wallet pointer in getCertsNumber");
        return -1;
    }
    jsize num = (jsize)dap_chain_wallet_get_certs_number((dap_chain_wallet_t *)walletPtr);
    log_it(L_DEBUG, "Got %d certificates", (int)num);
    return num;
}

JNIEXPORT void JNICALL Java_net_cellframe_sdk_wallet_DAPWalletAddress_close
  (JNIEnv *env, jclass clazz, jlong addressPtr) {
    if (addressPtr) {
        log_it(L_DEBUG, "Freeing wallet address");
        dap_chain_addr_t *addr = (dap_chain_addr_t *)addressPtr;
        DAP_DELETE(addr);
    }
}

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_wallet_DAPWallet_getAddress
  (JNIEnv *env, jclass clazz, jlong walletPtr, jlong netId) {
    
    if (!walletPtr) {
        log_it(L_ERROR, "Invalid wallet pointer in getAddress");
        return 0;
    }
    dap_chain_net_id_t chain_net_id = {.uint64 = (uint64_t)netId};
    
    dap_chain_addr_t *addr = dap_chain_wallet_get_addr((dap_chain_wallet_t *)walletPtr, chain_net_id);
    if (!addr) {
        log_it(L_ERROR, "Failed to get wallet address for network ID: %llu %p ", (uint64_t)netId, (void*)walletPtr);
        return 0;
    }
    
    return (jlong)addr;
}



JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_wallet_DAPWallet_createNative
  (JNIEnv *env, jclass clazz, jstring path, jstring name, jstring signType, jstring seed, jstring password, jboolean useSha2, jboolean useVersion0) {
    log_it(L_DEBUG, "Creating wallet");
    
    const char *pathStr = path ? (*env)->GetStringUTFChars(env, path, NULL) : "./";
    const char *nameStr = name ? (*env)->GetStringUTFChars(env, name, NULL) : "wallet";
    const char *seedStr = seed ? (*env)->GetStringUTFChars(env, seed, NULL) : NULL;
    const char *signTypeStr = signType ? (*env)->GetStringUTFChars(env, signType, NULL) : "sig_dil";
    const char *passwordStr = password ? (*env)->GetStringUTFChars(env, password, NULL) : NULL;

    log_it(L_DEBUG, "Creating wallet with type: %s", signTypeStr);
    
    dap_chain_wallet_t *wallet = NULL;
    dap_sign_type_t sigType = dap_sign_type_from_str(signTypeStr);
    
    if (!seedStr) {
        log_it(L_DEBUG, "Creating wallet without seed");
        wallet = dap_chain_wallet_create(nameStr, pathStr, sigType, passwordStr);
        if (!wallet) {
            log_it(L_ERROR, "Failed to create wallet");
        }
    } else {
        log_it(L_DEBUG, "Creating wallet with seed");
        uint8_t seed_hash[DAP_HASH_FAST_SIZE];
        if (!get_seed_hash(seedStr, passwordStr ? passwordStr : "", useSha2, seed_hash)) {
            log_it(L_ERROR, "Failed to get seed hash");
        } else {
            wallet = dap_chain_wallet_create_with_seed(nameStr, pathStr, sigType, seed_hash, DAP_HASH_FAST_SIZE, passwordStr);
            if (!wallet) {
                log_it(L_ERROR, "Failed to create wallet with seed");
            }
        }
    }

    if (path) (*env)->ReleaseStringUTFChars(env, path, pathStr);
    if (name) (*env)->ReleaseStringUTFChars(env, name, nameStr);
    if (signType) (*env)->ReleaseStringUTFChars(env, signType, signTypeStr);
    if (seed) (*env)->ReleaseStringUTFChars(env, seed, seedStr);
    if (password) (*env)->ReleaseStringUTFChars(env, password, passwordStr);

    return (jlong)wallet;
}


JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_wallet_DAPWallet_getEncKey
  (JNIEnv *env, jclass clazz, jlong walletPtr) {
    if (!walletPtr) {
        log_it(L_ERROR, "Invalid wallet pointer in getEncKey");
        return 0;
    }
    dap_chain_wallet_t *wallet = (dap_chain_wallet_t *)walletPtr;
    dap_enc_key_t *encKey = dap_chain_wallet_get_key(wallet, 0);
    return (jlong)encKey;
}