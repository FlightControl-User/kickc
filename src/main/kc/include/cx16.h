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
#include <mos6522.h>
#include <cx16-vera.h>

#pragma zp_reserve(0x00..0x21, 0x80..0xA8)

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

__address(0x00) unsigned char BRAM;
__address(0x01) unsigned char BROM;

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

typedef unsigned char       bram_bank_t;             ///< Represents a bank in banked ram.
typedef unsigned char       brom_bank_t;             ///< Represents a bank in banked rom.
typedef unsigned char       vram_bank_t;             ///< Represents a bank in vera ram.
typedef void*               ram_ptr_t;               ///< Expresses a pointer to a location in main ram of the CX16..
typedef unsigned char*      bram_ptr_t;              ///< Expresses a pointer location in banked ram of the CX16, excluding any bank information!
typedef unsigned int        vram_offset_t;           ///< Expresses an offset location in vera ram, excluding any bank information!

inline void                 bank_push_set_bram(bram_bank_t bank);
inline void                 bank_push_bram();
inline void                 bank_set_bram(bram_bank_t bank);
inline void                 bank_pull_bram();
inline bram_bank_t          bank_get_bram();
inline bram_ptr_t           bank_bram_ptr_inc(char bank, char* sptr, unsigned int inc);
inline void                 bank_set_brom(brom_bank_t bank);
inline brom_bank_t          bank_get_brom();


unsigned char file_open(char channel, char device, char secondary, char*filename);
unsigned char file_load(char channel, char device, char secondary, bram_bank_t dbank, bram_ptr_t dptr, unsigned int size);
unsigned char file_close(char channel, char device, char secondary);
unsigned char file_load_bram(char channel, char device, char secondary, char* filename, bram_bank_t dbank, bram_ptr_t dptr);

void vpoke(vram_bank_t vbank, char* vaddr, char data);
char vpeek(vram_bank_t vbank, char* vaddr);

void memcpy_vram_ram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, ram_ptr_t sptr_ram, unsigned int num);
void memcpy_ram_vram(ram_ptr_t dptr, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned int num);
void memcpy_vram_bram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, bram_bank_t sbank_bram, bram_ptr_t sptr_bram, unsigned int num);
void memcpy8_vram_vram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned char num8);
void memcpy_vram_vram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned int num16);
void memcpy_vram_vram_inc(vram_bank_t dbank_vram, vram_offset_t doffset_vram, unsigned char dinc, vram_bank_t sbank_vram, vram_offset_t soffset_vram, unsigned char sinc, unsigned int num );
void memset_vram(vram_bank_t dbank_vram, vram_offset_t doffset_vram, unsigned char data, unsigned int num);

