
/**
 * @file cx16.c
 * @author Jesper Gravgaard / Sven Van de Velde
 * @brief Contains functions to control the features of the Commander X16.
 * Commander X16 Functions.
 * https://www.commanderx16.com/forum/index.php?/about-faq/
 * https://github.com/commanderx16/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md
 * @version 0.1
 * @date 2021-06-13
 *
 * @copyright Copyright (c) 2021
 *
 */

#ifndef __CX16__
#error "Target platform must be cx16"
#endif

#include <cx16-irq.h>

// Initializer for X16 Commander interrupt vector
#pragma constructor_for(cx16_irq_reset, cx16_irq_relay, cx16_nmi_reset, cx16_nmi_relay, cx16_brk_reset, cx16_brk_relay)

__mem __export volatile IRQ_TYPE nmi_relay;
__mem __export volatile IRQ_TYPE brk_relay;
__mem __export volatile IRQ_TYPE isr_vsync;

void cx16_nmi_reset() {
    nmi_relay = *(IRQ_TYPE*)0xFFFE;
}

void cx16_nmi_relay(IRQ_TYPE nmi) {
    *HARDWARE_IRQ = nmi;
}

void cx16_irq_reset() {
    isr_vsync = *(IRQ_TYPE*)0x0314;
}

void cx16_irq_relay(IRQ_TYPE irq) {
    *KERNEL_IRQ = irq;
}

void cx16_brk_reset() {
    isr_vsync = *(IRQ_TYPE*)0x0316;
}

void cx16_brk_relay(IRQ_TYPE brk) {
    *KERNEL_BRK = brk;
}

void cx16_brk_debugger() {
    {asm {
        .byte $db
    }}
}

void cx16_brk_debug() {
    cx16_brk_relay(&cx16_brk_debugger);
}