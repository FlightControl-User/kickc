  // Commodore 64 PRG executable file
.file [name="zpparammin.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label SCREEN2 = $400+$28

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] sum::b#0 = main::i#2 + 1 -- vbuaa=vbuz1_plus_1 
  lda.z i
  clc
  adc #1
  // [3] sum::c#0 = main::i#2 + 2 -- vbuxx=vbuz1_plus_2 
  ldx.z i
  inx
  inx
  // [4] sum::a#0 = main::i#2 -- vbuyy=vbuz1 
  ldy.z i
  // [5] call sum
  jsr sum
  // [6] sum::return#0 = sum::return#1
  // main::@2
  // [7] main::$2 = sum::return#0
  // [8] SCREEN[main::i#2] = main::$2 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta SCREEN,y
  // [9] sum2::b#0 = main::i#2 + 1 -- vbuaa=vbuz1_plus_1 
  tya
  clc
  adc #1
  // [10] sum2::c#0 = main::i#2 + 2 -- vbuxx=vbuz1_plus_2 
  ldx.z i
  inx
  inx
  // [11] sum2::a#0 = main::i#2 -- vbuyy=vbuz1 
  // [12] call sum2
  jsr sum2
  // [13] sum2::return#0 = sum2::return#1
  // main::@3
  // [14] main::$5 = sum2::return#0
  // [15] SCREEN2[main::i#2] = main::$5 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta SCREEN2,y
  // [16] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [17] if(main::i#1!=$b) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z i
  bne __b1
  // main::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // sum
// __register(A) char sum(__register(Y) char a, __register(A) char b, __register(X) char c)
sum: {

    // constants

    // variables

    // [19] sum::$0 = sum::a#0 + sum::b#0 -- vbuaa=vbuyy_plus_vbuaa 
  sty.z $ff
  clc
  adc.z $ff
  // [20] sum::return#1 = sum::$0 + sum::c#0 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // sum::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // sum2
// __register(A) char sum2(__register(Y) char a, __register(A) char b, __register(X) char c)
sum2: {

    // constants

    // variables

    // [22] sum2::$0 = sum2::a#0 + sum2::b#0 -- vbuaa=vbuyy_plus_vbuaa 
  sty.z $ff
  clc
  adc.z $ff
  // [23] sum2::return#1 = sum2::$0 + sum2::c#0 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // sum2::@return
  // [24] return 
  rts
}

    // File Data Internal or Ignore

