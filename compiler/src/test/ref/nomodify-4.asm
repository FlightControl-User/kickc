  // Commodore 64 PRG executable file
.file [name="nomodify-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that a nomodify parameter works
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

    // variables

    // [1] call print
  // [5] phi from main to print [phi:main->print]
  // [5] phi print::c#2 = 'a' [phi:main->print#0] -- vbuaa=vbuc1 
  lda #'a'
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [5] phi from main::@1 to print [phi:main::@1->print]
  // [5] phi print::c#2 = 'b' [phi:main::@1->print#0] -- vbuaa=vbuc1 
  lda #'b'
  jsr print
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__register(A) const char c)
print: {

    // constants

    // variables

    // [6] *SCREEN = print::c#2 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // print::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore

