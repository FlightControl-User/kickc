  // Commodore 64 PRG executable file
.file [name="halfscii.prg", type="prg", segments="Program"]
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
  .label CHARGEN = $d000
  .label PROCPORT = 1
  .label D018 = $d018
  .label CHARSET4 = $2800

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label chargen = 2
  .label chargen1 = 4
  .label charset4 = 6
  .label main__1 = 8
  .label main__11 = 9
  .label main__21 = $a
  .label main__30 = $b
    // asm { sei  }
  sei
  // [1] *PROCPORT = $32 -- _deref_pbuc1=vbuc2 
  lda #$32
  sta.z PROCPORT
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::charset4#10 = CHARSET4 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<CHARSET4
  sta.z charset4
  lda #>CHARSET4
  sta.z charset4+1
  // [2] phi main::chargen#10 = CHARGEN [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<CHARGEN
  sta.z chargen
  lda #>CHARGEN
  sta.z chargen+1
  // [2] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [2] phi main::charset4#10 = main::charset4#1 [phi:main::@5->main::@1#0] -- register_copy 
  // [2] phi main::chargen#10 = main::chargen#1 [phi:main::@5->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [3] main::chargen1#0 = main::chargen#10 + 1 -- pbuz1=pbuz2_plus_1 
  clc
  lda.z chargen
  adc #1
  sta.z chargen1
  lda.z chargen+1
  adc #0
  sta.z chargen1+1
  // [4] main::$1 = *main::chargen#10 & $60 -- vbuz1=_deref_pbuz2_band_vbuc1 
  lda #$60
  ldy #0
  and (chargen),y
  sta.z main__1
  // [5] main::$2 = *main::chargen1#0 & $60 -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #$60
  and (chargen1),y
  // [6] main::$3 = main::$2 >> 2 -- vbuaa=vbuaa_ror_2 
  lsr
  lsr
  // [7] main::$4 = main::$1 | main::$3 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z main__1
  // [8] main::$5 = main::$4 >> 1 -- vbuaa=vbuaa_ror_1 
  lsr
  // [9] main::$6 = main::$5 >> 2 -- vbuaa=vbuaa_ror_2 
  lsr
  lsr
  // [10] main::bits#0 = bits_count[main::$6] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda bits_count,y
  // [11] if(main::bits#0<2) goto main::@2 -- vbuaa_lt_vbuc1_then_la1 
  cmp #2
  bcc __b6
  // [12] phi from main::@1 to main::@6 [phi:main::@1->main::@6]
  // main::@6
  // [13] phi from main::@6 to main::@2 [phi:main::@6->main::@2]
  // [13] phi main::bits_gen#9 = 1 [phi:main::@6->main::@2#0] -- vbuaa=vbuc1 
  lda #1
  jmp __b2
  // [13] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b6:
  // [13] phi main::bits_gen#9 = 0 [phi:main::@1->main::@2#0] -- vbuaa=vbuc1 
  lda #0
  // main::@2
__b2:
  // [14] main::bits_gen#1 = main::bits_gen#9 << 1 -- vbuxx=vbuaa_rol_1 
  asl
  tax
  // [15] main::$11 = *main::chargen#10 & $18 -- vbuz1=_deref_pbuz2_band_vbuc1 
  lda #$18
  ldy #0
  and (chargen),y
  sta.z main__11
  // [16] main::$12 = *main::chargen1#0 & $18 -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #$18
  and (chargen1),y
  // [17] main::$13 = main::$12 >> 2 -- vbuaa=vbuaa_ror_2 
  lsr
  lsr
  // [18] main::$14 = main::$11 | main::$13 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z main__11
  // [19] main::$15 = main::$14 >> 1 -- vbuaa=vbuaa_ror_1 
  lsr
  // [20] main::bits#1 = bits_count[main::$15] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda bits_count,y
  // [21] if(main::bits#1<2) goto main::@3 -- vbuaa_lt_vbuc1_then_la1 
  cmp #2
  bcc __b3
  // main::@7
  // [22] main::bits_gen#4 = main::bits_gen#1 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [23] phi from main::@2 main::@7 to main::@3 [phi:main::@2/main::@7->main::@3]
  // [23] phi main::bits_gen#11 = main::bits_gen#1 [phi:main::@2/main::@7->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [24] main::bits_gen#14 = main::bits_gen#11 << 1 -- vbuxx=vbuxx_rol_1 
  txa
  asl
  tax
  // [25] main::$20 = *main::chargen#10 & 6 -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #6
  ldy #0
  and (chargen),y
  // [26] main::$21 = main::$20 << 1 -- vbuz1=vbuaa_rol_1 
  asl
  sta.z main__21
  // [27] main::$22 = *main::chargen1#0 & 6 -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #6
  and (chargen1),y
  // [28] main::$23 = main::$22 >> 1 -- vbuaa=vbuaa_ror_1 
  lsr
  // [29] main::$24 = main::$21 | main::$23 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z main__21
  // [30] main::bits#2 = bits_count[main::$24] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda bits_count,y
  // [31] if(main::bits#2<2) goto main::@4 -- vbuaa_lt_vbuc1_then_la1 
  cmp #2
  bcc __b4
  // main::@8
  // [32] main::bits_gen#6 = main::bits_gen#14 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [33] phi from main::@3 main::@8 to main::@4 [phi:main::@3/main::@8->main::@4]
  // [33] phi main::bits_gen#13 = main::bits_gen#14 [phi:main::@3/main::@8->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [34] main::bits_gen#16 = main::bits_gen#13 << 1 -- vbuxx=vbuxx_rol_1 
  txa
  asl
  tax
  // [35] main::$29 = *main::chargen#10 & 1 -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #1
  ldy #0
  and (chargen),y
  // [36] main::$30 = main::$29 << 2 -- vbuz1=vbuaa_rol_2 
  asl
  asl
  sta.z main__30
  // [37] main::$31 = *main::chargen1#0 & 1 -- vbuaa=_deref_pbuz1_band_vbuc1 
  lda #1
  and (chargen1),y
  // [38] main::$32 = main::$30 | main::$31 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z main__30
  // [39] main::bits#3 = bits_count[main::$32] -- vbuaa=pbuc1_derefidx_vbuaa 
  tay
  lda bits_count,y
  // [40] if(main::bits#3<2) goto main::@5 -- vbuaa_lt_vbuc1_then_la1 
  cmp #2
  bcc __b5
  // main::@9
  // [41] main::bits_gen#8 = main::bits_gen#16 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [42] phi from main::@4 main::@9 to main::@5 [phi:main::@4/main::@9->main::@5]
  // [42] phi main::bits_gen#15 = main::bits_gen#16 [phi:main::@4/main::@9->main::@5#0] -- register_copy 
  // main::@5
__b5:
  // [43] main::bits_gen#7 = main::bits_gen#15 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [44] *main::charset4#10 = main::bits_gen#7 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (charset4),y
  // [45] main::charset4#1 = ++ main::charset4#10 -- pbuz1=_inc_pbuz1 
  inc.z charset4
  bne !+
  inc.z charset4+1
!:
  // [46] main::chargen#1 = main::chargen#10 + 2 -- pbuz1=pbuz1_plus_vbuc1 
  lda #2
  clc
  adc.z chargen
  sta.z chargen
  bcc !+
  inc.z chargen+1
!:
  // [47] if(main::chargen#1<CHARGEN+$800) goto main::@1 -- pbuz1_lt_pbuc1_then_la1 
  lda.z chargen+1
  cmp #>CHARGEN+$800
  bcs !__b1+
  jmp __b1
!__b1:
  bne !+
  lda.z chargen
  cmp #<CHARGEN+$800
  bcs !__b1+
  jmp __b1
!__b1:
!:
  // main::@10
  // [48] *PROCPORT = $37 -- _deref_pbuc1=vbuc2 
  lda #$37
  sta.z PROCPORT
  // asm { cli  }
  cli
  // [50] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // [50] phi main::i#2 = 0 [phi:main::@10->main::@11#0] -- vbuxx=vbuc1 
  ldx #0
  // [50] phi from main::@11 to main::@11 [phi:main::@11->main::@11]
  // [50] phi main::i#2 = main::i#1 [phi:main::@11->main::@11#0] -- register_copy 
  // main::@11
__b11:
  // [51] SCREEN[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // [52] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [53] if(main::i#1!=0) goto main::@11 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b11
  // main::@12
  // [54] *D018 = $19 -- _deref_pbuc1=vbuc2 
  lda #$19
  sta D018
  // main::@return
  // [55] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  bits_count: .byte 0, 1, 1, 2, 1, 2, 2, 3, 1, 2, 2, 3, 2, 3, 3, 4

