/**
 * @file cx16.h
 * @author Jesper Gravgaard / Sven Van de Velde
 * @brief Contains functions to control the features of the Commander X16.
 * Commander X16 Functions.
 * https://www.commanderx16.com/forum/index.php?/about-faq/
 * https://github.com/commanderx16/x16-docs/blob/master/Commander%20X16%20Programmer's%20Reference%20Guide.md
 * @version 0.2
 * @date 2022-01-29
 *
 * @copyright Copyright (c) 2022
 *
 */



#ifndef __CX16__
#error "Target platform must be cx16"
#endif

#include <cx16.h>

typedef void (*IRQ_TYPE)(void);                       ///< Pointer to interrupt function.

/// Interrupt Vectors
/// https://github.com/commanderx16/x16-emulator/wiki/(ASM-Programming)-Interrupts-and-interrupt-handling

// The vector used when the KERNAL serves IRQ interrupts

/// $FFFE	(ROM) Universal interrupt vector - The vector used when the HARDWARE serves IRQ interrupts
IRQ_TYPE* HARDWARE_IRQ = (IRQ_TYPE*)0xfffe;
/// $0314	(RAM) IRQ vector - The vector used when the KERNAL serves IRQ interrupts
IRQ_TYPE* KERNEL_IRQ = (IRQ_TYPE*)0x0314;
/// $0316	(RAM) BRK vector - The vector used when the KERNAL serves IRQ caused by a BRK
IRQ_TYPE* KERNEL_BRK = (IRQ_TYPE*)0x0316;

void cx16_nmi_reset();
void cx16_nmi_relay(IRQ_TYPE nmi);
void cx16_irq_reset();
void cx16_irq_relay(IRQ_TYPE irq);
void cx16_brk_reset();
void cx16_brk_relay(IRQ_TYPE brk);
void cx16_brk_debugger();
void cx16_brk_debug();