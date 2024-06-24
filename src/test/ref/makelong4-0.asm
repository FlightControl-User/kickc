  // Commodore 64 PRG executable file
.file [name="makelong4-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test MAKELONG4()
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

  .label main__4 = 2
  .label lolo = 6
  .label lohi = 7
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::lolo#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z lolo
  // main::@1
__b1:
  // [2] if(main::lolo#2<$64) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z lolo
  cmp #$64
  bcc __b3
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b3:
  // [4] phi main::lohi#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z lohi
  // main::@2
__b2:
  // [5] if(main::lohi#2<$64) goto main::@4 -- vbuz1_lt_vbuc1_then_la1 
  lda.z lohi
  cmp #$64
  bcc __b5
  // main::@3
  // [6] main::lolo#1 = ++ main::lolo#2 -- vbuz1=_inc_vbuz1 
  inc.z lolo
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::lolo#2 = main::lolo#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
  // [7] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
__b5:
  // [7] phi main::hilo#2 = 0 [phi:main::@2->main::@4#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@4
__b4:
  // [8] if(main::hilo#2<$64) goto main::@6 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$64
  bcc __b8
  // main::@5
  // [9] main::lohi#1 = ++ main::lohi#2 -- vbuz1=_inc_vbuz1 
  inc.z lohi
  // [4] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [4] phi main::lohi#2 = main::lohi#1 [phi:main::@5->main::@2#0] -- register_copy 
  jmp __b2
  // [10] phi from main::@4 to main::@6 [phi:main::@4->main::@6]
__b8:
  // [10] phi main::hihi#2 = 0 [phi:main::@4->main::@6#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@6
__b6:
  // [11] if(main::hihi#2<$64) goto main::@7 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$64
  bcc __b7
  // main::@8
  // [12] main::hilo#1 = ++ main::hilo#2 -- vbuyy=_inc_vbuyy 
  iny
  // [7] phi from main::@8 to main::@4 [phi:main::@8->main::@4]
  // [7] phi main::hilo#2 = main::hilo#1 [phi:main::@8->main::@4#0] -- register_copy 
  jmp __b4
  // [13] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
__b7:
  // [14] main::$4 = call MAKELONG4(main::hihi#2, main::hilo#2, main::lohi#2, main::lolo#2) -- vduz1=_makelong4_(vbuz2)_(vbuz3)_(vbuyy)_(vbuxx) 
  lda.z main.lolo
  sta.z main.main__4
  lda.z main.lohi
  sta.z main.main__4+1
  sty.z main.main__4+2
  stx.z main.main__4+3
  // [15] *main::SCREEN = main::$4 -- _deref_pduc1=vduz1 
  lda.z main__4
  sta SCREEN
  lda.z main__4+1
  sta SCREEN+1
  lda.z main__4+2
  sta SCREEN+2
  lda.z main__4+3
  sta SCREEN+3
  // [16] main::hihi#1 = ++ main::hihi#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] phi from main::@7 to main::@6 [phi:main::@7->main::@6]
  // [10] phi main::hihi#2 = main::hihi#1 [phi:main::@7->main::@6#0] -- register_copy 
  jmp __b6
}

  
  
  
  
    // File Data Internal or Ignore

