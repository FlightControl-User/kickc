  // Commodore 64 PRG executable file
.file [name="const-param.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that the compiler optimizes when the same parameter value is passed into a function in all calls
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label reverse = $80
  .label screen = $400

    // variables

    // [1] call sum
  // [14] phi from main to sum [phi:main->sum]
  // [14] phi sum::b#3 = 'c' [phi:main->sum#0] -- vbuaa=vbuc1 
  lda #'c'
  jsr sum
  // [2] sum::return#0 = sum::return#3
  // main::@1
  // [3] main::$0 = sum::return#0
  // [4] *main::screen = main::$0 -- _deref_pbuc1=vbuaa 
  sta screen
  // [5] call sum
  // [14] phi from main::@1 to sum [phi:main::@1->sum]
  // [14] phi sum::b#3 = 'm' [phi:main::@1->sum#0] -- vbuaa=vbuc1 
  lda #'m'
  jsr sum
  // [6] sum::return#1 = sum::return#3
  // main::@2
  // [7] main::$1 = sum::return#1
  // [8] *(main::screen+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta screen+1
  // [9] call sum
  // [14] phi from main::@2 to sum [phi:main::@2->sum]
  // [14] phi sum::b#3 = 'l' [phi:main::@2->sum#0] -- vbuaa=vbuc1 
  lda #'l'
  jsr sum
  // [10] sum::return#2 = sum::return#3
  // main::@3
  // [11] main::$2 = sum::return#2
  // [12] *(main::screen+2) = main::$2 -- _deref_pbuc1=vbuaa 
  sta screen+2
  // main::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // sum
// __register(A) char sum(char a, __register(A) char b)
sum: {

    // constants

    // variables

    // [15] sum::return#3 = main::reverse + sum::b#3 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #main.reverse
  // sum::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

