#pragma target(rt)
// Exercise the RT KERNAL interface through the public CBM header.
#pragma encoding(petscii_mixed)
#include <cbm.h>

char* const result = (char*)0x0400;

void main() {
    cbm_k_clrscr(3);
    *((unsigned int*)result) = cbm_k_screen();
    cbm_k_settim(0x123456UL);
    *((unsigned long*)(result + 2)) = cbm_k_rdtim();
    result[6] = cbm_k_stop();

    cbm_k_setmsg(0);
    cbm_k_setlfs(2, 8, CBM_WRITE);
    cbm_k_setnam("data");
    result[12] = cbm_k_open();
    cbm_k_ckout(2);
    cbm_k_chrout(0x41);
    cbm_k_chrout(0x42);
    cbm_k_clrch();
    cbm_k_close(2);

    cbm_k_setlfs(2, 8, CBM_READ);
    cbm_k_setnam("data");
    result[13] = cbm_k_open();
    cbm_k_chkin(2);
    result[7] = cbm_k_chrin();
    result[8] = cbm_k_getin();
    result[9] = cbm_k_readst();
    cbm_k_clall();
    result[10] = cbm_k_chkin(2);

    // Load the saved bytes at a different address using secondary address zero.
    cbm_k_setlfs(3, 8, 0);
    cbm_k_setnam("image");
    result[11] = cbm_k_save(result + 7, result + 9);
    *((char**)(result + 14)) = cbm_k_load(0, (char*)0x0500);

    cbm_k_setnam("missing");
    result[16] = cbm_k_open();
    *((char**)(result + 17)) = cbm_k_load(0, (char*)0x0500);
    cbm_k_plot_set(17, 9);
    *((unsigned int*)(result + 19)) = cbm_k_plot_get();
}
