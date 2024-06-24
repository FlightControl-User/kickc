  // Commodore 64 PRG executable file
.file [name="liverange-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test effective live range and register allocation
// Here out::b, print::b and main::b can have the same allocation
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

  .label a = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::a#7 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z a
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::a#7 = main::a#1 [phi:main::@5->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::b#4 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::b#4 = main::b#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [3] phi main::c#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [3] phi from main::@6 to main::@3 [phi:main::@6->main::@3]
  // [3] phi main::c#2 = main::c#1 [phi:main::@6->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [4] main::ca#0 = main::c#2 + main::a#7 -- vbuaa=vbuyy_plus_vbuz1 
  tya
  clc
  adc.z a
  // [5] print::b#0 = main::b#4
  // [6] print::ca#0 = main::ca#0
  // [7] call print
  jsr print
  // main::@6
  // [8] main::c#1 = ++ main::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [9] if(main::c#1!=$65) goto main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$65
  bne __b3
  // main::@4
  // [10] main::b#1 = ++ main::b#4 -- vbuxx=_inc_vbuxx 
  inx
  // [11] if(main::b#1!=$65) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b2
  // main::@5
  // [12] main::a#1 = ++ main::a#7 -- vbuz1=_inc_vbuz1 
  inc.z a
  // [13] if(main::a#1!=$65) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$65
  cmp.z a
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__register(X) char b, __register(A) char ca)
print: {

    // constants

    // variables

    // [15] out::b#0 = print::b#0
  // [16] out::ca#0 = print::ca#0
  // [17] call out
  jsr out
  // print::@return
  // [18] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(X) char b, __register(A) char ca)
out: {

    // constants

    // variables

    // [19] *(SCREEN+$3e7) = ++ *(SCREEN+$3e7) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN+$3e7
  // [20] SCREEN[out::b#0] = out::ca#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // out::@return
  // [21] return 
  rts
}

    // File Data Internal or Ignore

