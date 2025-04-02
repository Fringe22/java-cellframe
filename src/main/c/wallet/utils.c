#include "utils.h"
#include "dap_common.h"
#include "dap_hash.h"

#define LOG_TAG "DAPWallet"

bool get_seed_hash(const char *seedStr, const char *passwordStr, bool legacy_mode, uint8_t *out) {
    if (legacy_mode) { //sha256 + seed+password
        //sha256 problem here
        /*
        char *trimmed_seed = DAP_NEW_Z_SIZE(char, strlen(seedStr) + strlen(passwordStr) + 1);
        size_t j = 0;
        for(size_t i = 0; i < strlen(seedStr); i++) {
            if(!isspace(seedStr[i])) {
                trimmed_seed[j++] = seedStr[i];
            }
        }
        strcat(trimmed_seed, passwordStr);
        uint8_t hash_bytes[32];
        sha256(out, (const uint8_t*)seedStr, strlen(seedStr));
        DAP_DEL_Z(trimmed_seed)
               return 0;
        */
       log_it(L_DEBUG, "get_seed_hash: legacy_mode not supported for now");
       return false;
    } else {
        return dap_hash_fast(seedStr, strlen(seedStr), (dap_chain_hash_fast_t*)out);
    }
}
