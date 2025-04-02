#include <stdbool.h>
#include <stdint.h>

#ifdef __cplusplus      
extern "C" {
#endif

bool get_seed_hash(const char *seedStr, const char *passwordStr, bool legacy_mode, uint8_t *out);

#ifdef __cplusplus
}
#endif
