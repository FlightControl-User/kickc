  // Commodore 64 PRG executable file
.file [name="chargen.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label PROCPORT = 1
  .label CHARGEN = $d000
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label CHAR_A = CHARGEN+8

    // variables

  .label sc = 2
  .label bits = 4
  .label y = 5
    // asm { sei  }
  sei
  // [1] *PROCPORT = $32 -- _deref_pbuc1=vbuc2 
  lda #$32
  sta.z PROCPORT
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::sc#7 = SCREEN [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z sc
  lda #>SCREEN
  sta.z sc+1
  // [2] phi main::y#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [2] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [2] phi main::sc#7 = main::sc#2 [phi:main::@5->main::@1#0] -- register_copy 
  // [2] phi main::y#2 = main::y#1 [phi:main::@5->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [3] main::bits#0 = main::CHAR_A#0[main::y#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z y
  lda CHAR_A,y
  sta.z bits
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [4] phi main::x#2 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [4] phi main::sc#3 = main::sc#7 [phi:main::@1->main::@2#1] -- register_copy 
  // [4] phi main::bits#2 = main::bits#0 [phi:main::@1->main::@2#2] -- register_copy 
  // [4] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [4] phi main::x#2 = main::x#1 [phi:main::@3->main::@2#0] -- register_copy 
  // [4] phi main::sc#3 = main::sc#1 [phi:main::@3->main::@2#1] -- register_copy 
  // [4] phi main::bits#2 = main::bits#1 [phi:main::@3->main::@2#2] -- register_copy 
  // main::@2
__b2:
  // [5] main::$1 = main::bits#2 & $80 -- vbuaa=vbuz1_band_vbuc1 
  lda #$80
  and.z bits
  // [6] if(main::$1==0) goto main::@3 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b4
  // [7] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // main::@4
  // [8] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [8] phi main::c#2 = '*' [phi:main::@4->main::@3#0] -- vbuaa=vbuc1 
  lda #'*'
  jmp __b3
  // [8] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
__b4:
  // [8] phi main::c#2 = '.' [phi:main::@2->main::@3#0] -- vbuaa=vbuc1 
  lda #'.'
  // main::@3
__b3:
  // [9] *main::sc#3 = main::c#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (sc),y
  // [10] main::sc#1 = ++ main::sc#3 -- pbuz1=_inc_pbuz1 
  inc.z sc
  bne !+
  inc.z sc+1
!:
  // [11] main::bits#1 = main::bits#2 << 1 -- vbuz1=vbuz1_rol_1 
  asl.z bits
  // [12] main::x#1 = ++ main::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [13] if(main::x#1!=8) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b2
  // main::@5
  // [14] main::sc#2 = main::sc#1 + $20 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$20
  clc
  adc.z sc
  sta.z sc
  bcc !+
  inc.z sc+1
!:
  // [15] main::y#1 = ++ main::y#2 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [16] if(main::y#1!=8) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z y
  bne __b1
  // main::@6
  // [17] *PROCPORT = $37 -- _deref_pbuc1=vbuc2 
  lda #$37
  sta.z PROCPORT
  // asm { cli  }
  cli
  // main::@return
  // [19] return 
  rts
}

    // File Data Internal or Ignore

