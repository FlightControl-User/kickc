  // Commodore 64 PRG executable file
.file [name="summin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label s1 = 2
  .label s3 = 3
    // [1] call sum
  // [14] phi from main to sum [phi:main->sum]
  // [14] phi sum::b#3 = 2 [phi:main->sum#0] -- vbuaa=vbuc1 
  lda #2
  // [14] phi sum::a#3 = 1 [phi:main->sum#1] -- vbuxx=vbuc1 
  ldx #1
  jsr sum
  // [2] sum::return#0 = sum::return#3
  // main::@1
  // [3] main::s1#0 = sum::return#0 -- vbuz1=vbuaa 
  sta.z s1
  // [4] call sum
  // [14] phi from main::@1 to sum [phi:main::@1->sum]
  // [14] phi sum::b#3 = 4 [phi:main::@1->sum#0] -- vbuaa=vbuc1 
  lda #4
  // [14] phi sum::a#3 = 3 [phi:main::@1->sum#1] -- vbuxx=vbuc1 
  ldx #3
  jsr sum
  // [5] sum::return#1 = sum::return#3
  // main::@2
  // [6] main::s2#0 = sum::return#1 -- vbuyy=vbuaa 
  tay
  // [7] call sum
  // [14] phi from main::@2 to sum [phi:main::@2->sum]
  // [14] phi sum::b#3 = $d [phi:main::@2->sum#0] -- vbuaa=vbuc1 
  lda #$d
  // [14] phi sum::a#3 = 9 [phi:main::@2->sum#1] -- vbuxx=vbuc1 
  ldx #9
  jsr sum
  // [8] sum::return#2 = sum::return#3
  // main::@3
  // [9] main::s3#0 = sum::return#2 -- vbuz1=vbuaa 
  sta.z s3
  // [10] main::$3 = main::s1#0 + main::s2#0 -- vbuaa=vbuz1_plus_vbuyy 
  tya
  clc
  adc.z s1
  // [11] main::s4#0 = main::$3 + main::s3#0 -- vbuaa=vbuaa_plus_vbuz1 
  clc
  adc.z s3
  // [12] *screen = main::s4#0 -- _deref_pbuc1=vbuaa 
  sta screen
  // main::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // sum
// __register(A) char sum(__register(X) char a, __register(A) char b)
sum: {

    // constants

    // variables

    // [15] sum::return#3 = sum::a#3 + sum::b#3 -- vbuaa=vbuxx_plus_vbuaa 
  stx.z $ff
  clc
  adc.z $ff
  // sum::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

