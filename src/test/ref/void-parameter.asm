  // Commodore 64 PRG executable file
.file [name="void-parameter.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that void-parameter works top specify function takes no parameters
// Output is "..." in the top left corner of the screen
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
  // [7] phi from main to print [phi:main->print]
  // [7] phi idx#13 = 0 [phi:main->print#0] -- vbuxx=vbuc1 
  ldx #0
  jsr print
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call print
  // [7] phi from main::@1 to print [phi:main::@1->print]
  // [7] phi idx#13 = idx#14 [phi:main::@1->print#0] -- register_copy 
  jsr print
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call print
  // [7] phi from main::@2 to print [phi:main::@2->print]
  // [7] phi idx#13 = idx#14 [phi:main::@2->print#0] -- register_copy 
  jsr print
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // print
// void print()
print: {

    // constants

    // variables

    // [8] SCREEN[idx#13] = '.' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'.'
  sta SCREEN,x
  // [9] idx#14 = ++ idx#13 -- vbuxx=_inc_vbuxx 
  inx
  // print::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

