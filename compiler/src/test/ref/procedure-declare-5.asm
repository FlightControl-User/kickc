  // Commodore 64 PRG executable file
.file [name="procedure-declare-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Procedure Declaration - a void procedure declared with empty parenthesis
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // f
// char f()
f: {

    // constants
  .label return = 7

    // variables

    // f::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] call f
  // [4] phi from main to f [phi:main->f]
  jsr f
  // main::@1
  // [2] *main::SCREEN = f::return#0 -- _deref_pbuc1=vbuc2 
  lda #f.return
  sta SCREEN
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

