  // Commodore 64 PRG executable file
.file [name="struct-31.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with MemberUnwind behavior - simple members and local initializer
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const point1_x = 2
  .const point1_y = 3

    // variables

    // [0] *SCREEN = main::point1_x -- _deref_pbuc1=vbuc2 
  lda #point1_x
  sta SCREEN
  // [1] *(SCREEN+1) = main::point1_y -- _deref_pbuc1=vbuc2 
  lda #point1_y
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

