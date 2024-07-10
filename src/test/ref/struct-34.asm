  // Commodore 64 PRG executable file
.file [name="struct-34.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Struct - forced __ssa
  // Global constants and variables

    // constants
  .label point_x = 2
  .label point_y = 3
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = point_x#0 -- _deref_pbuc1=vbuc2 
  lda #point_x
  sta SCREEN
  // [1] *(SCREEN+1) = point_y#0 -- _deref_pbuc1=vbuc2 
  lda #point_y
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

