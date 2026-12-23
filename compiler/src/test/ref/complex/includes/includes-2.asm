  // Commodore 64 PRG executable file
.file [name="includes-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Includes a local file with the same name as a system library
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // strlen
// A local stdlib include file
// unsigned int strlen(char *str)
strlen: {

    // constants
  .label return = 'x'

    // variables

    // strlen::@return
  // [5] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call strlen
  // [4] phi from main to strlen [phi:main->strlen]
  jsr strlen
  // main::@1
  // [2] *SCREEN = (char)strlen::return#0 -- _deref_pbuc1=vbuc2 
  lda #strlen.return
  sta SCREEN
  // main::@return
  // [3] return 
  rts
}

    // File Data Internal or Ignore

