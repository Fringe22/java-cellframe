#include "dap_chain_datum_tx_jni.h"
#include "dap_common.h"
#include "dap_chain_datum_tx.h"
#include "dap_chain_net_tx.h"


#define LOG_TAG "DAPDatumTx"

JNIEXPORT void JNICALL Java_net_cellframe_sdk_datum_DAPDatumTx_close
  (JNIEnv *env, jobject obj, jlong nativeHandle) {
    dap_chain_datum_tx_t *datumTx = (dap_chain_datum_tx_t *)nativeHandle;
    dap_chain_datum_tx_delete(datumTx);
}  

JNIEXPORT jlong JNICALL Java_net_cellframe_sdk_datum_DAPDatumTx_fromJSON
  (JNIEnv *env, jobject obj, jstring json, jobjectArray outerr) {
    const char *jsonStr = (*env)->GetStringUTFChars(env, json, NULL);

    if (!jsonStr){
        log_it(L_ERROR, "Can't get json string");
        (*env)->SetObjectArrayElement(env, outerr, 0, (*env)->NewStringUTF(env, "{\"error\":\"Can't get json string\"}"));
        return 0;
    }
    
    struct json_object *jsonObj = json_tokener_parse(jsonStr);
    if (!jsonObj){
        log_it(L_ERROR, "Can't parse json");
        (*env)->ReleaseStringUTFChars(env, json, jsonStr);
        (*env)->SetObjectArrayElement(env, outerr, 0, (*env)->NewStringUTF(env, "{\"error\":\"Can't parse json\"}"));
        return 0;
    }

    dap_chain_datum_tx_t *datumTx = NULL;
    json_object *jobjErrors = json_object_new_array();
    
    if (dap_chain_net_tx_create_by_json(jsonObj, NULL, jobjErrors, &datumTx, NULL, NULL) == 0){
        return (jlong)datumTx;
    } else {
        log_it(L_ERROR, "Can't create datum tx");
        const char *l_out_buf = json_object_to_json_string_ext(jobjErrors, JSON_C_TO_STRING_PRETTY);
        (*env)->SetObjectArrayElement(env, outerr, 0, (*env)->NewStringUTF(env, l_out_buf));
        (*env)->ReleaseStringUTFChars(env, json, jsonStr);
        return 0;
    }

    (*env)->ReleaseStringUTFChars(env, json, jsonStr);
    return (jlong)datumTx;
}

JNIEXPORT jstring JNICALL Java_net_cellframe_sdk_datum_DAPDatumTx_toJSON
  (JNIEnv *env, jobject obj, jlong nativeHandle, jobjectArray outerr) {
    dap_chain_datum_tx_t *datumTx = (dap_chain_datum_tx_t *)nativeHandle;

    json_object *l_out_json = json_object_new_object();
    char *l_out = NULL;

    int res = dap_chain_net_tx_to_json(datumTx, l_out_json);
    if (0 == res){
        const char *l_out_buf = json_object_to_json_string_ext(l_out_json, JSON_C_TO_STRING_PRETTY);
        l_out = dap_strdup(l_out_buf);
    }
    else {
        log_it(L_ERROR, "Can't convert datum tx to json %d", res);
        jstring errorMsg = (*env)->NewStringUTF(env, "Error converting datum to JSON");
        (*env)->SetObjectArrayElement(env, outerr, 0, errorMsg);
        return NULL;
    }
    
    jstring result = (*env)->NewStringUTF(env, l_out);
    DAP_FREE(l_out);
    return result;
}

