  // Commodore 64 PRG executable file
.file [name="liverange-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test effective live range and register allocation
// Here outsw::sw and outw::w should have the same allocation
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

  .label sw = 4
  .label w = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi idx#31 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::sw#2 = -$14 [phi:main->main::@1#1] -- vwsz1=vwsc1 
  lda #<-$14
  sta.z sw
  lda #>-$14
  sta.z sw+1
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi idx#31 = idx#11 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::sw#2 = main::sw#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] outsw::sw#0 = main::sw#2 -- vwsz1=vwsz2 
  lda.z sw
  sta.z outsw.sw
  lda.z sw+1
  sta.z outsw.sw+1
  // [3] call outsw
  jsr outsw
  // main::@3
  // [4] main::sw#1 = ++ main::sw#2 -- vwsz1=_inc_vwsz1 
  inc.z sw
  bne !+
  inc.z sw+1
!:
  // [5] if(main::sw#1!=$14) goto main::@1 -- vwsz1_neq_vwuc1_then_la1 
  lda.z sw+1
  cmp #>$14
  bne __b1
  lda.z sw
  cmp #<$14
  bne __b1
  // [6] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [6] phi main::w#2 = 0 [phi:main::@3->main::@2#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z w
  sta.z w+1
  // [6] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [6] phi main::w#2 = main::w#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [7] outw::w#0 = main::w#2
  // [8] call outw
  // [20] phi from main::@2 to outw [phi:main::@2->outw]
  // [20] phi idx#35 = idx#11 [phi:main::@2->outw#0] -- register_copy 
  // [20] phi outw::w#2 = outw::w#0 [phi:main::@2->outw#1] -- register_copy 
  jsr outw
  // main::@4
  // [9] main::w#1 = ++ main::w#2 -- vwuz1=_inc_vwuz1 
  inc.z w
  bne !+
  inc.z w+1
!:
  // [10] if(main::w#1!=$28) goto main::@2 -- vwuz1_neq_vbuc1_then_la1 
  lda.z w+1
  bne __b2
  lda.z w
  cmp #$28
  bne __b2
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // outsw
// void outsw(__zp(2) int sw)
outsw: {

    // constants

    // variables

  .label sw = 2
    // [12] if(outsw::sw#0>=0) goto outsw::@1 -- vwsz1_ge_0_then_la1 
  lda.z sw+1
  bpl __b1
  // [13] phi from outsw to outsw::@2 [phi:outsw->outsw::@2]
  // outsw::@2
  // [14] call out
  // [38] phi from outsw::@2 to out [phi:outsw::@2->out]
  // [38] phi out::c#5 = '-' [phi:outsw::@2->out#0] -- vbuaa=vbuc1 
  lda #'-'
  // [38] phi idx#27 = idx#31 [phi:outsw::@2->out#1] -- register_copy 
  jsr out
  // outsw::@3
  // [15] outsw::sw#1 = - outsw::sw#0 -- vwsz1=_neg_vwsz1 
  lda #0
  sec
  sbc.z sw
  sta.z sw
  lda #0
  sbc.z sw+1
  sta.z sw+1
  // [16] phi from outsw outsw::@3 to outsw::@1 [phi:outsw/outsw::@3->outsw::@1]
  // [16] phi idx#33 = idx#31 [phi:outsw/outsw::@3->outsw::@1#0] -- register_copy 
  // [16] phi outsw::sw#3 = outsw::sw#0 [phi:outsw/outsw::@3->outsw::@1#1] -- register_copy 
  // outsw::@1
__b1:
  // [17] outw::w#1 = (unsigned int)outsw::sw#3
  // [18] call outw
  // [20] phi from outsw::@1 to outw [phi:outsw::@1->outw]
  // [20] phi idx#35 = idx#33 [phi:outsw::@1->outw#0] -- register_copy 
  // [20] phi outw::w#2 = outw::w#1 [phi:outsw::@1->outw#1] -- register_copy 
  jsr outw
  // outsw::@return
  // [19] return 
  rts
}

    // code segment
.segment Code
  // outw
// void outw(__zp(2) unsigned int w)
outw: {

    // constants

    // variables

  .label w = 2
    // [21] outw::$0 = byte1  outw::w#2 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [22] outw::$1 = outw::$0 << 4 -- vbuaa=vbuaa_rol_4 
  asl
  asl
  asl
  asl
  // [23] out::c#1 = HEXTAB[outw::$1] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEXTAB,y
  // [24] call out
  // [38] phi from outw to out [phi:outw->out]
  // [38] phi out::c#5 = out::c#1 [phi:outw->out#0] -- register_copy 
  // [38] phi idx#27 = idx#35 [phi:outw->out#1] -- register_copy 
  jsr out
  // outw::@1
  // [25] outw::$3 = byte1  outw::w#2 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [26] outw::$4 = outw::$3 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [27] out::c#2 = HEXTAB[outw::$4] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEXTAB,y
  // [28] call out
  // [38] phi from outw::@1 to out [phi:outw::@1->out]
  // [38] phi out::c#5 = out::c#2 [phi:outw::@1->out#0] -- register_copy 
  // [38] phi idx#27 = idx#11 [phi:outw::@1->out#1] -- register_copy 
  jsr out
  // outw::@2
  // [29] outw::$6 = byte0  outw::w#2 -- vbuaa=_byte0_vwuz1 
  lda.z w
  // [30] outw::$7 = outw::$6 << 4 -- vbuaa=vbuaa_rol_4 
  asl
  asl
  asl
  asl
  // [31] out::c#3 = HEXTAB[outw::$7] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEXTAB,y
  // [32] call out
  // [38] phi from outw::@2 to out [phi:outw::@2->out]
  // [38] phi out::c#5 = out::c#3 [phi:outw::@2->out#0] -- register_copy 
  // [38] phi idx#27 = idx#11 [phi:outw::@2->out#1] -- register_copy 
  jsr out
  // outw::@3
  // [33] outw::$9 = byte0  outw::w#2 -- vbuaa=_byte0_vwuz1 
  lda.z w
  // [34] outw::$10 = outw::$9 & $f -- vbuaa=vbuaa_band_vbuc1 
  and #$f
  // [35] out::c#4 = HEXTAB[outw::$10] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda HEXTAB,y
  // [36] call out
  // [38] phi from outw::@3 to out [phi:outw::@3->out]
  // [38] phi out::c#5 = out::c#4 [phi:outw::@3->out#0] -- register_copy 
  // [38] phi idx#27 = idx#11 [phi:outw::@3->out#1] -- register_copy 
  jsr out
  // outw::@return
  // [37] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(A) char c)
out: {

    // constants

    // variables

    // [39] idx#11 = ++ idx#27 -- vbuxx=_inc_vbuxx 
  inx
  // [40] SCREEN[idx#11] = out::c#5 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // out::@return
  // [41] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  HEXTAB: .text "0123456789abcdef"
  .byte 0

