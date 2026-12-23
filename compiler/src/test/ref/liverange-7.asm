  // Commodore 64 PRG executable file
.file [name="liverange-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test effective live range and register allocation
// Here main::c, out2::c and out::c can all have the same allocation - and the global idx can be allocated to a hardware register.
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi idx#17 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::c#2 = 0 [phi:main->main::@1#1] -- vbuaa=vbuc1 
  txa
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi idx#17 = idx#14 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::c#2 = main::c#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] out2::c#0 = main::c#2
  // [3] call out2
  jsr out2
  // main::@2
  // [4] main::c#1 = ++ main::c#2 -- vbuaa=_inc_vbuaa 
  clc
  adc #1
  // [5] if(main::c#1!=$28) goto main::@1 -- vbuaa_neq_vbuc1_then_la1 
  cmp #$28
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // out2
// void out2(__register(A) char c)
out2: {

    // constants

    // variables

    // [7] out::c#0 = out2::c#0
  // [8] call out
  jsr out
  // out2::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(A) char c)
out: {

    // constants

    // variables

    // [10] idx#14 = ++ idx#17 -- vbuxx=_inc_vbuxx 
  inx
  // [11] SCREEN[idx#14] = out::c#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // out::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

