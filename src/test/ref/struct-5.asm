  // Commodore 64 PRG executable file
.file [name="struct-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - struct return value
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] call point
  // [5] phi from main to point [phi:main->point]
  jsr point
  // main::@1
  // [2] *main::SCREEN = point::p_x -- _deref_pbuc1=vbuc2 
  lda #point.p_x
  sta SCREEN
  // [3] *(main::SCREEN+1) = point::p_y -- _deref_pbuc1=vbuc2 
  lda #point.p_y
  sta SCREEN+1
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // point
// struct Point point()
point: {

    // constants
  .label p_x = 2
  .label p_y = 3

    // variables

    // point::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

