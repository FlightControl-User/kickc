  // Commodore 64 PRG executable file
.file [name="liverange-8.prg", type="prg", segments="Program"]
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
  // [1] phi idx#19 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::c#2 = 0 [phi:main->main::@1#1] -- vbuaa=vbuc1 
  txa
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi idx#19 = idx#16 [phi:main::@2->main::@1#0] -- register_copy 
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
  // [12] phi from out2 to out [phi:out2->out]
  // [12] phi out::c#2 = out::c#0 [phi:out2->out#0] -- register_copy 
  // [12] phi idx#15 = idx#19 [phi:out2->out#1] -- register_copy 
  jsr out
  // out2::@1
  // [9] out::c#1 = out2::c#0
  // [10] call out
  // [12] phi from out2::@1 to out [phi:out2::@1->out]
  // [12] phi out::c#2 = out::c#1 [phi:out2::@1->out#0] -- register_copy 
  // [12] phi idx#15 = idx#16 [phi:out2::@1->out#1] -- register_copy 
  jsr out
  // out2::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(A) char c)
out: {

    // constants

    // variables

    // [13] idx#16 = ++ idx#15 -- vbuxx=_inc_vbuxx 
  inx
  // [14] SCREEN[idx#16] = out::c#2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // out::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

