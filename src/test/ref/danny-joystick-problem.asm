  // Commodore 64 PRG executable file
.file [name="danny-joystick-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests problem writing/reading joystick encountered by Danny Spijksma
// https://www.protovision.games/hardw/build4player.php?language=en&fbclid=IwAR1MJLgQjOU0zVa0ax2aNeGa-xVbE9IGY9zC6b6eInTV4HQzoUAoCPoXu14
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS6526_CIA_PORT_B = 1
  /// The CIA#2: Serial bus, RS-232, VIC memory bank
  .label CIA2 = $dd00
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_B) = *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_B) & $7f -- _deref_pbuc1=_deref_pbuc1_band_vbuc2 
  lda #$7f
  and CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_B
  sta CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_B
  // asm { lda#0  }
  lda #0
  // [2] main::port4Value#0 = *((char *)CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_B) -- vbuaa=_deref_pbuc1 
  lda CIA2+OFFSET_STRUCT_MOS6526_CIA_PORT_B
  // [3] *SCREEN = main::port4Value#0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

