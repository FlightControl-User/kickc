#pragma target(c64)
// Compile with each native target's actual platform defines and jump table.
#include <cbm.h>
#ifdef __PET__
#include <conio.h>
#include <pet.h>
__interrupt void pet_irq() {
    *DEFAULT_SCREEN = 1;
}
#endif

void main() {
#ifdef __PET__
    *KERNEL_IRQ = &pet_irq;
    *((unsigned char*)0x1803) = kbhit();
    *((unsigned char*)0x1804) = screensizex();
#endif
    *((unsigned int*)0x1800) = cbm_k_screen();
    *((unsigned char*)0x1802) = cbm_k_stop();
    cbm_k_chrout(cbm_k_getin());
#if defined(__C128__) || (defined(__MEGA65__) && !defined(__MEGA65_C64__))
    cbm_k_setbnk(3, 5);
#endif
#if defined(__MEGA65__) && !defined(__MEGA65_C64__)
    *((unsigned char*)0x1803) = cbm_k_scan_stop_key();
    cbm_k_settim(0x05143057UL);
#else
    cbm_k_udtim();
#ifndef __PET__
    cbm_k_settim(0x123456UL);
    *((unsigned int*)0x1804) = cbm_k_iobase();
#endif
#endif
#ifndef __PET__
    *((unsigned long*)0x1806) = cbm_k_rdtim();
    cbm_k_close(15);
#endif
#ifdef __CX16__
    cx16_k_screen_set_mode(CX16_SCREEN_MODE_40);
    cx16_k_screen_set_charset(0, (char*)0x6400);
#endif
}
