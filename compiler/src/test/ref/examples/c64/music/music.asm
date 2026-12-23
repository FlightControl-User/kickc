  // Commodore 64 PRG executable file
.file [name="music.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A simple SID music player playing music in the main loop.
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR = $20
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  // Pointer to the music init routine
  .label musicInit = MUSIC
  // Pointer to the music play routine
  .label musicPlay = MUSIC+3

    // variables

    // code segment
.segment Code
  // main
// Play the music 
// void main()
main: {

    // constants

    // variables

    // [1] callexecute *musicInit  -- call__deref_pprc1 
  // Initialize the music
  jsr musicInit
// Wait for the RASTER
  // main::@1
__b1:
  // [2] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)!=$fd) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$fd
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  bne __b1
  // main::@2
  // [3] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  // [4] callexecute *musicPlay  -- call__deref_pprc1 
  // Play the music
  jsr musicPlay
  // main::@3
  // [5] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) = -- *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec VICII+OFFSET_STRUCT_MOS6569_VICII_BORDER_COLOR
  jmp __b1
}

  // File Data Internal or Ignore
.segment Data
.pc = $1000 "MUSIC"
// SID tune at an absolute address
MUSIC:
.const music = LoadSid("toiletrensdyr.sid")
    .fill music.size, music.getData(i)


