#include "dap_wallet.h"
#include "dap_chain_wallet.h"
#include "dap_common.h"
#include "dap_chain_net.h"
#include "dap_sign.h"
#include <string.h>
#include <stdio.h>
#include <inttypes.h>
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
        log_it(L_ERROR, "Failed to get wallet address for network ID: %u %p ddd", (uint64_t)netId, (void*)walletPtr);
        return 0;
    }
    
    return (jlong)addr;
}

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_wallet_DAPWallet_createFromSeed
  (JNIEnv *env, jclass clazz, jstring fileName, jstring seed, jstring signType, jboolean useSha2, jboolean useVersion0, jintArray outStat) {
    const char *fileNameStr = (*env)->GetStringUTFChars(env, fileName, NULL);
    const char *seedStr = (*env)->GetStringUTFChars(env, seed, NULL);
    const char *signTypeStr = (*env)->GetStringUTFChars(env, signType, NULL);
    unsigned int status = 0;

    log_it(L_DEBUG, "Creating wallet from seed with type: %s", signTypeStr);
    
    dap_sign_type_t sigType = dap_sign_type_from_str(signTypeStr);
    
    dap_chain_wallet_t *wallet = dap_chain_wallet_create_with_seed(
        fileNameStr, 
        ".", 
        sigType, 
        seedStr,
        strlen(seedStr), 
        NULL 
    );

    (*env)->ReleaseStringUTFChars(env, seed, seedStr);
    (*env)->ReleaseStringUTFChars(env, signType, signTypeStr);

    jint *outStatArr = (*env)->GetIntArrayElements(env, outStat, NULL);
    outStatArr[0] = (jint)status;
    (*env)->ReleaseIntArrayElements(env, outStat, outStatArr, 0);

    if (!wallet) {
        log_it(L_ERROR, "Failed to create wallet from seed, status: %u", status);
        return 0;
    }

    log_it(L_DEBUG, "Successfully created wallet from seed");
    return (jlong)wallet;
}
