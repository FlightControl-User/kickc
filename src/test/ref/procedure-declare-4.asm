  // Commodore 64 PRG executable file
.file [name="procedure-declare-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Procedure Declaration - a procedure with paramters&return declared multiple times & defined
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // sum
// Calculate sum of two integers plus 1
// __register(A) char sum(__register(X) char q, __register(A) char w)
sum: {

    // constants

    // variables

    // [11] sum::$0 = sum::q#2 + sum::w#2 -- vbuaa=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  // [12] sum::return#0 = sum::$0 + 1 -- vbuaa=vbuaa_plus_1 
  clc
  adc #1
  // sum::@return
  // [13] return 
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

    // [1] call sum
  // [10] phi from main to sum [phi:main->sum]
  // [10] phi sum::w#2 = 1 [phi:main->sum#0] -- vbuaa=vbuc1 
  lda #1
  // [10] phi sum::q#2 = 'a' [phi:main->sum#1] -- vbuxx=vbuc1 
  ldx #'a'
  jsr sum
  // [2] sum::return#2 = sum::return#0
  // main::@1
  // [3] main::$0 = sum::return#2
  // [4] *main::SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [5] call sum
  // [10] phi from main::@1 to sum [phi:main::@1->sum]
  // [10] phi sum::w#2 = 2 [phi:main::@1->sum#0] -- vbuaa=vbuc1 
  lda #2
  // [10] phi sum::q#2 = 'b' [phi:main::@1->sum#1] -- vbuxx=vbuc1 
  ldx #'b'
  jsr sum
  // [6] sum::return#3 = sum::return#0
  // main::@2
  // [7] main::$1 = sum::return#3
  // [8] *(main::SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

