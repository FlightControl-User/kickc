  // Commodore 64 PRG executable file
.file [name="struct-25.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - member array sizeof
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 4
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = SIZEOF_STRUCT_POINT -- _deref_pbuc1=vbuc2 
  lda #SIZEOF_STRUCT_POINT
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

