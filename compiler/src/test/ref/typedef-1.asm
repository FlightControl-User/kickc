  // Commodore 64 PRG executable file
.file [name="typedef-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINTDEF_Y = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const p_x = 4
  .const p_y = 7
  .label SCREEN = $400

    // variables

    // [0] *((char *)main::SCREEN) = main::p_x -- _deref_pbuc1=vbuc2 
  lda #p_x
  sta SCREEN
  // [1] *((char *)main::SCREEN+OFFSET_STRUCT_POINTDEF_Y) = main::p_y -- _deref_pbuc1=vbuc2 
  lda #p_y
  sta SCREEN+OFFSET_STRUCT_POINTDEF_Y
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

