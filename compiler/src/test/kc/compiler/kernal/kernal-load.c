#pragma target(rt)
// Load a mounted PRG at its embedded address, then verify against another buffer.
#pragma encoding(petscii_mixed)
#include <cbm.h>

void main() {
    char** const result = (char**)0x0400;
    cbm_k_setlfs(2, 8, 1);
    cbm_k_setnam("image");
    result[0] = cbm_k_load(0, (char*)0x0500);
    cbm_k_setlfs(2, 8, 0);
    result[1] = cbm_k_load(1, (char*)0x0500);
    *((char*)0x0404) = cbm_k_readst();
}
