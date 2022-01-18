/**
 * @file cx16.h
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
#include <mos6522.h>


#pragma zp_reserve(0x00..0x01, 0x80..0xA8, 0xFE, 0xFF)

/**
 * @brief The VIA#1: ROM/RAM Bank Control
 * Port A Bits 0-7 RAM bank
 * Port B Bits 0-2 ROM bank
 * Port B Bits 3-7 [TBD] *  *  *  *  *
 */
struct MOS6522_VIA * const VIA1 = (struct MOS6522_VIA*)0x9f60;

/**
 * @brief The VIA#2: Peripherals control
 * Port A Bit  0   KBD PS/2 DAT
 * Port A Bit  1   KBD PS/2 CLK
 * Port A Bit  2   [TBD]
 * Port A Bit  3   JOY1/2 LATCH
 * Port A Bit  4   JOY1 DATA
 * Port A Bit  5   JOY1/2 CLK
 * Port A Bit  6   JOY2 DATA
 * Port A Bit  7   [TBD]
 * Port B Bit  0   MOUSE PS/2 DAT
 * Port B Bit  1   MOUSE PS/2 CLK
 * Port B Bits 2-7 [TBD]
 * kNOTE: The pin assignment of the NES/SNES controller is likely to change.
 */
struct MOS6522_VIA * const VIA2 = (struct MOS6522_VIA*)0x9f70;

/// Interrupt Vectors
/// https://github.com/commanderx16/x16-emulator/wiki/(ASM-Programming)-Interrupts-and-interrupt-handling

/**
 * @brief Pointer to interrupt function
 *
 */
typedef void (*IRQ_TYPE)(void);

// The vector used when the KERNAL serves IRQ interrupts

/// $FFFE	(ROM) Universal interrupt vector - The vector used when the HARDWARE serves IRQ interrupts
IRQ_TYPE* const HARDWARE_IRQ = (IRQ_TYPE*)0xfffe;
/// $0314	(RAM) IRQ vector - The vector used when the KERNAL serves IRQ interrupts
IRQ_TYPE* const KERNEL_IRQ = (IRQ_TYPE*)0x0314;
/// $0316	(RAM) BRK vector - The vector used when the KERNAL serves IRQ caused by a BRK
IRQ_TYPE* const KERNEL_BRK = (IRQ_TYPE*)0x0316;


byte const CX16_ROM_KERNAL = 0;
byte const CX16_ROM_BASIC = 4;

/// VRAM Address of the default screen
char * const DEFAULT_SCREEN = (char*)0x0000;
/// VRAM Bank (0/1) of the default screen
char * const DEFAULT_SCREEN_VBANK = (char*)0;

typedef unsigned char    cx16_bank;             ///< A bank representation for banked ram or banked vera ram.
typedef void*            cx16_ram_ptr;          ///< Expresses a pointer to a location in main ram of the CX16..
typedef unsigned char*   cx16_bram_ptr;         ///< Expresses a pointer location in banked ram of the CX16, excluding any bank information!
typedef unsigned int     cx16_vram_offset;      ///< Expresses an offset location in vera ram, excluding any bank information!

inline cx16_bank         cx16_bram_bank_set(cx16_bank bank);
inline cx16_bank         cx16_bram_bank_get();
inline cx16_bram_ptr     cx16_bram_ptr_inc(char bank, char* sptr, unsigned int inc);
inline cx16_bank         cx16_brom_bank_set(unsigned char bank);
inline cx16_bank         cx16_brom_bank_get();

#include <cx16-vera.h>
#include <cx16-veralib.h>

inline dword cx16_bram_user();

unsigned int cx16_bram_load(char channel, char device, char secondary, char* filename, cx16_bank bank, cx16_bram_ptr sptr);

/// Put a single byte into VRAM.
/// Uses VERA DATA0
/// @param vbank Which 64K VRAM bank to put data into (0/1)
/// @param vaddr The address in VRAM
/// @param data The data to put into VRAM
void vpoke(char vbank, char* vaddr, char data);

/// Read a single byte from VRAM.
/// Uses VERA DATA0
/// @param bank Which 64K VRAM bank to put data into (0/1)
/// @param addr The address in VRAM
/// @param returns The data to put into VRAM
char vpeek(char vbank, char* vaddr);

void cx16_cpy_vram_from_ram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_ram_ptr sptr_ram, unsigned int num);
void cx16_cpy_ram_from_vram(cx16_ram_ptr dptr, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned int num);
void cx16_cpy_vram_from_vram_inc(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, unsigned char dinc, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned char sinc, unsigned int num );
void cx16_cpy_vram_from_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned int num);
void cx16_cpy_vram_from_bram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_bram, cx16_bram_ptr sptr_bram, unsigned int num);
void cx16_cpy8_vram_from_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned char num8);
void cx16_cpy16_vram_from_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, cx16_bank sbank_vram, cx16_vram_offset soffset_vram, unsigned int num16);
void cx16_set_vram(cx16_bank dbank_vram, cx16_vram_offset doffset_vram, word data, word num);



