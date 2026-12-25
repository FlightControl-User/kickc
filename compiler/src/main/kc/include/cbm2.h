/// @file
/// CBM 510, 610, 620, 710 and 720. I/O addresses belong to bank 15.
#ifndef __CBM2__
#error "Target platform must be CBM-II"
#endif
#include <mos6525.h>
#include <mos6526.h>
#include <mos6551.h>
#include <mos6581.h>

volatile char* const CBM2_EXEC_BANK = (char*)0;
volatile char* const CBM2_INDIRECT_BANK = (char*)1;
const char CBM2_SYSTEM_BANK = 15;
const unsigned int CBM2_SCREEN = 0xd000;
const unsigned int CBM2_SID = 0xda00;
const unsigned int CBM2_CIA = 0xdc00;
const unsigned int CBM2_ACIA = 0xdd00;
const unsigned int CBM2_TPI1 = 0xde00;
const unsigned int CBM2_TPI2 = 0xdf00;
#ifdef __CBM510__
#include <mos6569.h>
#define CBM2_COLUMNS 40
const unsigned int CBM2_COLOR = 0xd400;
const unsigned int CBM2_VICII = 0xd800;
#else
#define CBM2_COLUMNS 80
const unsigned int CBM2_CRTC = 0xd800;
#endif

/// Access another bank while preserving the program's indirect bank.
unsigned char cbm2_peek(unsigned char bank, unsigned int address);
void cbm2_poke(unsigned char bank, unsigned int address, unsigned char value);
