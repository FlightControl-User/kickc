  // Commodore 64 PRG executable file
.file [name="cstyle-decl-function.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test declarations without body
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// Definition of main()
// void main()
main: {

    // constants

    // variables

    // [1] call sum
  // [10] phi from main to sum [phi:main->sum]
  // [10] phi sum::b#2 = 2 [phi:main->sum#0] -- vbuaa=vbuc1 
  lda #2
  // [10] phi sum::a#2 = 'a' [phi:main->sum#1] -- vbuxx=vbuc1 
  ldx #'a'
  jsr sum
  // [2] sum::return#0 = sum::return#2
  // main::@1
  // [3] main::$0 = sum::return#0
  // [4] *SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [5] call sum
  // [10] phi from main::@1 to sum [phi:main::@1->sum]
  // [10] phi sum::b#2 = $c [phi:main::@1->sum#0] -- vbuaa=vbuc1 
  lda #$c
  // [10] phi sum::a#2 = 'a' [phi:main::@1->sum#1] -- vbuxx=vbuc1 
  ldx #'a'
  jsr sum
  // [6] sum::return#1 = sum::return#2
  // main::@2
  // [7] main::$1 = sum::return#1
  // [8] *(SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // sum
// Definition of sum()
// __register(A) char sum(__register(X) char a, __register(A) char b)
sum: {

    // constants

    // variables

    // [11] sum::return#2 = sum::a#2 + sum::b#2 -- vbuaa=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  // sum::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

