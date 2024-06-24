  // Commodore 64 PRG executable file
.file [name="voronoi.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// The screen
  // Global constants and variables

    // constants
  .label FILL = $e6
  // The total number of voronoi points
  .label numpoints = 6
  .label SCREEN = $400
  .label COLORS = $d800

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call initscreen
  // [6] phi from main to initscreen [phi:main->initscreen]
  jsr initscreen
  // [2] phi from main main::@2 to main::@1 [phi:main/main::@2->main::@1]
  // main::@1
__b1:
  // [3] call render
  // [12] phi from main::@1 to render [phi:main::@1->render]
  jsr render
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call animate
  jsr animate
  jmp __b1
}

    // code segment
.segment Code
  // animate
// void animate()
animate: {

    // constants

    // variables

    // [27] animate::$0 = *XPOS + 1 -- vbuxx=_deref_pbuc1_plus_1 
  ldx XPOS
  inx
  // [28] *XPOS = animate::$0 -- _deref_pbuc1=vbuxx 
  stx XPOS
  // [29] if(*XPOS!=$28) goto animate::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$28
  cmp XPOS
  bne __b1
  // animate::@5
  // [30] *XPOS = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta XPOS
  // animate::@1
__b1:
  // [31] animate::$3 = *YPOS + 1 -- vbuxx=_deref_pbuc1_plus_1 
  ldx YPOS
  inx
  // [32] *YPOS = animate::$3 -- _deref_pbuc1=vbuxx 
  stx YPOS
  // [33] if(*YPOS!=$19) goto animate::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$19
  cmp YPOS
  bne __b2
  // animate::@6
  // [34] *YPOS = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta YPOS
  // animate::@2
__b2:
  // [35] animate::$6 = *(XPOS+1) - 1 -- vbuaa=_deref_pbuc1_minus_1 
  lda XPOS+1
  sec
  sbc #1
  // [36] *(XPOS+1) = animate::$6 -- _deref_pbuc1=vbuaa 
  sta XPOS+1
  // [37] if(*(XPOS+1)!=$ff) goto animate::@3 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp XPOS+1
  bne __b3
  // animate::@7
  // [38] *(XPOS+1) = $28 -- _deref_pbuc1=vbuc2 
  lda #$28
  sta XPOS+1
  // animate::@3
__b3:
  // [39] animate::$9 = *(YPOS+2) + 1 -- vbuaa=_deref_pbuc1_plus_1 
  lda YPOS+2
  clc
  adc #1
  // [40] *(YPOS+2) = animate::$9 -- _deref_pbuc1=vbuaa 
  sta YPOS+2
  // [41] if(*(YPOS+2)!=$19) goto animate::@4 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$19
  cmp YPOS+2
  bne __b4
  // animate::@8
  // [42] *(YPOS+2) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta YPOS+2
  // animate::@4
__b4:
  // [43] animate::$12 = *(YPOS+3) - 1 -- vbuxx=_deref_pbuc1_minus_1 
  ldx YPOS+3
  dex
  // [44] *(YPOS+3) = animate::$12 -- _deref_pbuc1=vbuxx 
  stx YPOS+3
  // [45] if(*(YPOS+3)!=$ff) goto animate::@return -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp YPOS+3
  bne __breturn
  // animate::@9
  // [46] *(YPOS+3) = $19 -- _deref_pbuc1=vbuc2 
  lda #$19
  sta YPOS+3
  // [47] animate::$15 = *(XPOS+3) + 7 -- vbuxx=_deref_pbuc1_plus_vbuc2 
  lax XPOS+3
  axs #-[7]
  // [48] *(XPOS+3) = animate::$15 -- _deref_pbuc1=vbuxx 
  stx XPOS+3
  // [49] if(*(XPOS+3)<$28) goto animate::@return -- _deref_pbuc1_lt_vbuc2_then_la1 
  txa
  cmp #$28
  bcc __breturn
  // animate::@10
  // [50] animate::$18 = *(XPOS+3) - $28 -- vbuxx=_deref_pbuc1_minus_vbuc2 
  lax XPOS+3
  axs #$28
  // [51] *(XPOS+3) = animate::$18 -- _deref_pbuc1=vbuxx 
  stx XPOS+3
  // animate::@return
__breturn:
  // [52] return 
  rts
}

    // code segment
.segment Code
  // initscreen
// void initscreen()
initscreen: {

    // constants

    // variables

  .label screen = 8
    // [7] phi from initscreen to initscreen::@1 [phi:initscreen->initscreen::@1]
  // [7] phi initscreen::screen#2 = SCREEN [phi:initscreen->initscreen::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z screen
  lda #>SCREEN
  sta.z screen+1
  // initscreen::@1
__b1:
  // [8] if(initscreen::screen#2<SCREEN+$3e8) goto initscreen::@2 -- pbuz1_lt_pbuc1_then_la1 
  lda.z screen+1
  cmp #>SCREEN+$3e8
  bcc __b2
  bne !+
  lda.z screen
  cmp #<SCREEN+$3e8
  bcc __b2
!:
  // initscreen::@return
  // [9] return 
  rts
  // initscreen::@2
__b2:
  // [10] *initscreen::screen#2 = FILL -- _deref_pbuz1=vbuc1 
  lda #FILL
  ldy #0
  sta (screen),y
  // [11] initscreen::screen#1 = ++ initscreen::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [7] phi from initscreen::@2 to initscreen::@1 [phi:initscreen::@2->initscreen::@1]
  // [7] phi initscreen::screen#2 = initscreen::screen#1 [phi:initscreen::@2->initscreen::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // render
// void render()
render: {

    // constants

    // variables

  .label colline = 8
  .label x = 4
  .label y = 6
    // [13] phi from render to render::@1 [phi:render->render::@1]
  // [13] phi render::colline#5 = COLORS [phi:render->render::@1#0] -- pbuz1=pbuc1 
  lda #<COLORS
  sta.z colline
  lda #>COLORS
  sta.z colline+1
  // [13] phi render::y#4 = 0 [phi:render->render::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [13] phi from render::@3 to render::@1 [phi:render::@3->render::@1]
  // [13] phi render::colline#5 = render::colline#1 [phi:render::@3->render::@1#0] -- register_copy 
  // [13] phi render::y#4 = render::y#1 [phi:render::@3->render::@1#1] -- register_copy 
  // render::@1
__b1:
  // [14] phi from render::@1 to render::@2 [phi:render::@1->render::@2]
  // [14] phi render::x#2 = 0 [phi:render::@1->render::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // [14] phi from render::@4 to render::@2 [phi:render::@4->render::@2]
  // [14] phi render::x#2 = render::x#1 [phi:render::@4->render::@2#0] -- register_copy 
  // render::@2
__b2:
  // [15] findcol::x#0 = render::x#2
  // [16] findcol::y#0 = render::y#4
  // [17] call findcol
  // [53] phi from render::@2 to findcol [phi:render::@2->findcol]
  jsr findcol
  // [18] findcol::return#0 = findcol::return#3 -- vbuaa=vbuxx 
  txa
  // render::@4
  // [19] render::col#0 = findcol::return#0
  // [20] render::colline#5[render::x#2] = render::col#0 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z x
  sta (colline),y
  // [21] render::x#1 = ++ render::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [22] if(render::x#1!=$28) goto render::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$28
  cmp.z x
  bne __b2
  // render::@3
  // [23] render::colline#1 = render::colline#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  clc
  adc.z colline
  sta.z colline
  bcc !+
  inc.z colline+1
!:
  // [24] render::y#1 = ++ render::y#4 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [25] if(render::y#1!=$19) goto render::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z y
  bne __b1
  // render::@return
  // [26] return 
  rts
}

    // code segment
.segment Code
  // findcol
// __register(X) char findcol(__zp(7) char x, __zp(6) char y)
findcol: {

    // constants

    // variables

  .label mindiff = 2
  .label yp = 3
  .label x = 4
  .label xp = 5
  .label y = 6
  .label i = 7
    // [54] phi from findcol to findcol::@1 [phi:findcol->findcol::@1]
  // [54] phi findcol::mindiff#10 = $ff [phi:findcol->findcol::@1#0] -- vbuz1=vbuc1 
  lda #$ff
  sta.z mindiff
  // [54] phi findcol::mincol#10 = 0 [phi:findcol->findcol::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [54] phi findcol::i#10 = 0 [phi:findcol->findcol::@1#2] -- vbuz1=vbuc1 
  txa
  sta.z i
  // findcol::@1
__b1:
  // [55] if(findcol::i#10<numpoints) goto findcol::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #numpoints
  bcc __b2
  // [56] phi from findcol::@1 to findcol::@return [phi:findcol::@1->findcol::@return]
  // [56] phi findcol::return#3 = findcol::mincol#10 [phi:findcol::@1->findcol::@return#0] -- register_copy 
  // findcol::@return
  // [57] return 
  rts
  // findcol::@2
__b2:
  // [58] findcol::xp#0 = XPOS[findcol::i#10] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z i
  lda XPOS,y
  sta.z xp
  // [59] findcol::yp#0 = YPOS[findcol::i#10] -- vbuz1=pbuc1_derefidx_vbuz2 
  lda YPOS,y
  sta.z yp
  // [60] if(findcol::x#0!=findcol::xp#0) goto findcol::@3 -- vbuz1_neq_vbuz2_then_la1 
  lda.z x
  cmp.z xp
  bne __b3
  // findcol::@9
  // [61] if(findcol::y#0!=findcol::yp#0) goto findcol::@3 -- vbuz1_neq_vbuz2_then_la1 
  lda.z y
  cmp.z yp
  bne __b3
  // [56] phi from findcol::@9 to findcol::@return [phi:findcol::@9->findcol::@return]
  // [56] phi findcol::return#3 = 0 [phi:findcol::@9->findcol::@return#0] -- vbuxx=vbuc1 
  ldx #0
  rts
  // findcol::@3
__b3:
  // [62] if(findcol::x#0<findcol::xp#0) goto findcol::@4 -- vbuz1_lt_vbuz2_then_la1 
  lda.z x
  cmp.z xp
  bcc __b4
  // findcol::@10
  // [63] findcol::diff#2 = findcol::x#0 - findcol::xp#0 -- vbuyy=vbuz1_minus_vbuz2 
  sec
  sbc.z xp
  tay
  // [64] phi from findcol::@10 findcol::@4 to findcol::@5 [phi:findcol::@10/findcol::@4->findcol::@5]
  // [64] phi findcol::diff#5 = findcol::diff#2 [phi:findcol::@10/findcol::@4->findcol::@5#0] -- register_copy 
  // findcol::@5
__b5:
  // [65] if(findcol::y#0<findcol::yp#0) goto findcol::@6 -- vbuz1_lt_vbuz2_then_la1 
  lda.z y
  cmp.z yp
  bcc __b6
  // findcol::@11
  // [66] findcol::$9 = findcol::y#0 - findcol::yp#0 -- vbuaa=vbuz1_minus_vbuz2 
  sec
  sbc.z yp
  // [67] findcol::diff#4 = findcol::diff#5 + findcol::$9 -- vbuaa=vbuyy_plus_vbuaa 
  sty.z $ff
  clc
  adc.z $ff
  // [68] phi from findcol::@11 findcol::@6 to findcol::@7 [phi:findcol::@11/findcol::@6->findcol::@7]
  // [68] phi findcol::diff#7 = findcol::diff#4 [phi:findcol::@11/findcol::@6->findcol::@7#0] -- register_copy 
  // findcol::@7
__b7:
  // [69] if(findcol::diff#7>=findcol::mindiff#10) goto findcol::@13 -- vbuaa_ge_vbuz1_then_la1 
  cmp.z mindiff
  bcs __b13
  // findcol::@12
  // [70] findcol::mincol#1 = COLS[findcol::i#10] -- vbuxx=pbuc1_derefidx_vbuz1 
  ldy.z i
  ldx COLS,y
  // [71] phi from findcol::@12 findcol::@13 to findcol::@8 [phi:findcol::@12/findcol::@13->findcol::@8]
  // [71] phi findcol::mindiff#12 = findcol::diff#7 [phi:findcol::@12/findcol::@13->findcol::@8#0] -- register_copy 
  // [71] phi findcol::mincol#4 = findcol::mincol#1 [phi:findcol::@12/findcol::@13->findcol::@8#1] -- register_copy 
  // findcol::@8
__b8:
  // [72] findcol::i#1 = ++ findcol::i#10 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [73] findcol::mindiff#13 = findcol::mindiff#12 -- vbuz1=vbuaa 
  sta.z mindiff
  // [54] phi from findcol::@8 to findcol::@1 [phi:findcol::@8->findcol::@1]
  // [54] phi findcol::mindiff#10 = findcol::mindiff#13 [phi:findcol::@8->findcol::@1#0] -- register_copy 
  // [54] phi findcol::mincol#10 = findcol::mincol#4 [phi:findcol::@8->findcol::@1#1] -- register_copy 
  // [54] phi findcol::i#10 = findcol::i#1 [phi:findcol::@8->findcol::@1#2] -- register_copy 
  jmp __b1
  // findcol::@13
__b13:
  // [74] findcol::mindiff#15 = findcol::mindiff#10 -- vbuaa=vbuz1 
  lda.z mindiff
  jmp __b8
  // findcol::@6
__b6:
  // [75] findcol::$11 = findcol::yp#0 - findcol::y#0 -- vbuaa=vbuz1_minus_vbuz2 
  lda.z yp
  sec
  sbc.z y
  // [76] findcol::diff#3 = findcol::diff#5 + findcol::$11 -- vbuaa=vbuyy_plus_vbuaa 
  sty.z $ff
  clc
  adc.z $ff
  jmp __b7
  // findcol::@4
__b4:
  // [77] findcol::diff#1 = findcol::xp#0 - findcol::x#0 -- vbuyy=vbuz1_minus_vbuz2 
  lda.z xp
  sec
  sbc.z x
  tay
  jmp __b5
}

    // File Data Internal or Ignore
.segment Data
  // Points to create the Voronoi from
  XPOS: .byte 5, $f, 6, $22, $15, $1f
.segment Data
  YPOS: .byte 5, 8, $e, 2, $11, $16
.segment Data
  COLS: .byte 1, 2, 3, 4, 5, 7

