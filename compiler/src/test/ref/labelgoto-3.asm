  // Commodore 64 PRG executable file
.file [name="labelgoto-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test labels/goto
// an infinite loop using goto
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

    // [1] phi from main to main::repeat [phi:main->main::repeat]
  // [1] phi main::i#2 = 0 [phi:main->main::repeat#0] -- vbuxx=vbuc1 
  ldx #0
  // main::repeat
repeat:
  // [2] main::SCREEN[main::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta SCREEN,x
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::repeat to main::repeat [phi:main::repeat->main::repeat]
  // [1] phi main::i#2 = main::i#1 [phi:main::repeat->main::repeat#0] -- register_copy 
  jmp repeat
}

    // File Data Internal or Ignore

