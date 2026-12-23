/// @file
/// Commodore PET 6502 screen and KERNAL vectors.
#ifndef __PET__
#error "Target platform must be PET"
#endif

char * const DEFAULT_SCREEN = (char*)0x8000;
#if defined(__PET8032__) || defined(__PET8096__) || defined(__PET8296__) || defined(__SUPERPET__)
#define PET_SCREEN_WIDTH 80
#else
#define PET_SCREEN_WIDTH 40
#endif

typedef void (*IRQ_TYPE)(void);
#ifdef __PET2001__
// The original ROM has no RAM vector for NMI.
IRQ_TYPE * const KERNEL_IRQ = (IRQ_TYPE*)0x0219;
#else
IRQ_TYPE * const KERNEL_IRQ = (IRQ_TYPE*)0x0090;
IRQ_TYPE * const KERNEL_NMI = (IRQ_TYPE*)0x0094;
#endif
IRQ_TYPE * const HARDWARE_IRQ = (IRQ_TYPE*)0xfffe;

const char BLACK = 0x0;
const char WHITE = 0x1;


