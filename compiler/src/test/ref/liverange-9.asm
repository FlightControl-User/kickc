  // Commodore 64 PRG executable file
.file [name="liverange-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test effective live range and register allocation
// Here main::c, outsw::c and outw::c can all have the same allocation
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
  // [1] phi idx#25 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::c#2 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi idx#25 = idx#22 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::c#2 = main::c#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] outsw::c#0 = main::c#2
  // [3] call outsw
  // [7] phi from main::@1 to outsw [phi:main::@1->outsw]
  jsr outsw
  // main::@2
  // [4] main::c#1 = ++ main::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] if(main::c#1!=$28) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$28
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // outsw
// void outsw(__register(Y) char c)
outsw: {

    // constants

    // variables

    // [8] call out
  // [12] phi from outsw to out [phi:outsw->out]
  // [12] phi out::c#3 = '-' [phi:outsw->out#0] -- vbuaa=vbuc1 
  lda #'-'
  // [12] phi idx#21 = idx#25 [phi:outsw->out#1] -- register_copy 
  jsr out
  // outsw::@1
  // [9] outw::c#0 = outsw::c#0
  // [10] call outw
  jsr outw
  // outsw::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // outw
// void outw(__register(Y) char c)
outw: {

    // constants

    // variables

    // [16] out::c#1 = outw::c#0 << 4 -- vbuaa=vbuyy_rol_4 
  tya
  asl
  asl
  asl
  asl
  // [17] call out
  // [12] phi from outw to out [phi:outw->out]
  // [12] phi out::c#3 = out::c#1 [phi:outw->out#0] -- register_copy 
  // [12] phi idx#21 = idx#22 [phi:outw->out#1] -- register_copy 
  jsr out
  // outw::@1
  // [18] out::c#2 = outw::c#0 & $f -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #$f
  // [19] call out
  // [12] phi from outw::@1 to out [phi:outw::@1->out]
  // [12] phi out::c#3 = out::c#2 [phi:outw::@1->out#0] -- register_copy 
  // [12] phi idx#21 = idx#22 [phi:outw::@1->out#1] -- register_copy 
  jsr out
  // outw::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(A) char c)
out: {

    // constants

    // variables

    // [13] idx#22 = ++ idx#21 -- vbuxx=_inc_vbuxx 
  inx
  // [14] SCREEN[idx#22] = out::c#3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // out::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

