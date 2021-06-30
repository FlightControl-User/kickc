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

// Interrupt Vectors
// https://github.com/commanderx16/x16-emulator/wiki/(ASM-Programming)-Interrupts-and-interrupt-handling

/**
 * @brief Pointer to interrupt function
 * 
 */
typedef void (*IRQ_TYPE)(void);

// The vector used when the KERNAL serves IRQ interrupts

/// $FFFE	(ROM) Universal interrupt vector - The vector used when the HARDWARE serves IRQ interrupts
IRQ_TYPE * const HARDWARE_IRQ = (IRQ_TYPE*)0xfffe;
/// $0314	(RAM) IRQ vector - The vector used when the KERNAL serves IRQ interrupts
IRQ_TYPE * const KERNEL_IRQ = (IRQ_TYPE*)0x0314;
/// $0316	(RAM) BRK vector - The vector used when the KERNAL serves IRQ caused by a BRK
IRQ_TYPE * const KERNEL_BRK = (IRQ_TYPE*)0x0316;


byte const CX16_ROM_KERNAL = 0;
byte const CX16_ROM_BASIC = 4;

/// VRAM Address of the default screen
char * const DEFAULT_SCREEN = (char*)0x0000;
/// VRAM Bank (0/1) of the default screen
char * const DEFAULT_SCREEN_VBANK = (char*)0;

typedef unsigned int     cx16_packed; ///< Packed pointer to a banked location in various rams.
typedef unsigned int     cx16_bram_packed; ///< Packed pointer to a location in banked ram between A000 and C000.
typedef unsigned int     cx16_vram_packed; ///< Packed pointer to a location in banked vera ram.
typedef unsigned char    cx16_bank; ///< A bank representation for banked ram or banked vera ram.
typedef unsigned char*   cx16_ptr; ///< A pointer location in ram or banked ram, excluding any bank information!
typedef void*            cx16_ram_ptr; ///< Pointer to a location in ram, excluding any bank information.
typedef unsigned int     cx16_offset; ///< A pointer location in vera ram, excluding any bank information!

inline cx16_bram_packed  cx16_bram_pack(cx16_bank bank, cx16_ptr ptr);
inline cx16_vram_packed  cx16_vram_pack(cx16_bank bank, cx16_offset offset);
inline cx16_bank         cx16_bram_unpack_bank(cx16_bram_packed bram_packed);
inline cx16_ptr          cx16_bram_unpack_ptr(cx16_bram_packed bram_packed);
inline cx16_bank         cx16_vram_unpack_bank(cx16_vram_packed vram_packed);
inline cx16_offset       cx16_vram_unpack_offset(cx16_vram_packed vram_packed);

inline unsigned char     cx16_bram_bank_set(cx16_bank bank);
inline unsigned char     cx16_bram_bank_get();
inline unsigned char*    cx16_bram_ptr_inc(char bank, char* sptr, unsigned int inc);
inline unsigned char     cx16_brom_bank_set(unsigned char bank);
inline unsigned char     cx16_brom_bank_get();

typedef unsigned int     cx16_size_packed; ///< Packed size information in 2 byte word, for bram and vram sizes.
typedef unsigned long    cx16_size; ///< Unpacked size information in a 4 byte dword, for bram and vram sizes.

inline cx16_size_packed  cx16_size_pack(cx16_size size);
inline cx16_size         cx16_size_unpack(cx16_size_packed size_packed);


#include <cx16-vera.h>
#include <cx16-veralib.h>

inline dword cx16_bram_user();

cx16_ptr cx16_load_ram_banked(char channel, char device, char secondary, char* filename, cx16_bank bank, cx16_ptr sptr);

void vpoke(char vbank, char* vaddr, char data);
char vpeek(char vbank, char* vaddr);

void cx16_cpy_vram_from_ram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_ram_ptr sptr_ram, unsigned int num );
void cx16_cpy_ram_from_vram(cx16_ram_ptr dptr, cx16_bank sbank_vram, cx16_offset soffset_vram, unsigned int num );
void cx16_cpy_vram_from_vram_inc(cx16_bank dbank_vram, cx16_offset doffset_vram, unsigned char dinc, cx16_bank sbank_vram, cx16_offset soffset_vram, unsigned char sinc, unsigned int num );
void cx16_cpy_vram_from_vram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_bank sbank_vram, cx16_offset soffset_vram, unsigned int num );
void cx16_cpy_vram_from_bram(cx16_bank dbank_vram, cx16_offset doffset_vram, cx16_bank sbank_bram, cx16_ptr sptr_bram, unsigned int num );
void cx16_set_vram(cx16_bank dbank_vram, cx16_offset doffset_vram, unsigned int data, unsigned int num );



