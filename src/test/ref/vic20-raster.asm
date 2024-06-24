  // Commodore VIC 20 unexpanded executable PRG file
.file [name="vic20-raster.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$1001]
.segmentdef Code [start=$100d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// VIC 20 Raster bars
/// @file
/// Commodore VIC 20 registers and memory layout
///
/// http://sleepingelephant.com/denial/wiki/index.php?title=Memory_Map
/// http://www.zimmers.net/anonftp/pub/cbm/vic20/manuals/VIC-20_Programmers_Reference_Guide_1st_Edition_6th_Printing.pdf
/// @file
/// MOS 6560/6561 VIDEO INTERFACE CHIP
///
/// Used in VIC 20
/// http://archive.6502.org/datasheets/mos_6560_6561_vic.pdf
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS6561_VIC_RASTER = 4
  .label OFFSET_STRUCT_MOS6561_VIC_BORDER_BACKGROUND_COLOR = $f
  /// The MOS 6560/6561 VIC Video Interface Chip
  .label VIC = $9000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { sei  }
  sei
  // main::@1
__b1:
  // [1] *((char *)VIC+OFFSET_STRUCT_MOS6561_VIC_BORDER_BACKGROUND_COLOR) = *((char *)VIC+OFFSET_STRUCT_MOS6561_VIC_RASTER) -- _deref_pbuc1=_deref_pbuc2 
  lda VIC+OFFSET_STRUCT_MOS6561_VIC_RASTER
  sta VIC+OFFSET_STRUCT_MOS6561_VIC_BORDER_BACKGROUND_COLOR
  jmp __b1
}

    // File Data Internal or Ignore

