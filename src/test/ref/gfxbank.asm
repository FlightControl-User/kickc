  // Commodore 64 PRG executable file
.file [name="gfxbank.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test minimization of constants
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR = 2
  /// The CIA#2: Serial bus, RS-232, VIC memory bank
  .label CIA2 = $dd00

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const vicSelectGfxBank1_toDd001_return = 3

    // variables

    // main::vicSelectGfxBank1
  // [1] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_A_DDR
  // [2] phi from main::vicSelectGfxBank1 to main::vicSelectGfxBank1_toDd001 [phi:main::vicSelectGfxBank1->main::vicSelectGfxBank1_toDd001]
  // main::vicSelectGfxBank1_toDd001
  // main::vicSelectGfxBank1_@1
  // [3] *((char *)CIA2) = main::vicSelectGfxBank1_toDd001_return#0 -- _deref_pbuc1=vbuc2 
  lda #vicSelectGfxBank1_toDd001_return
  sta CIA2
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

