  // Commodore 64 PRG executable file
.file [name="index-sizeof-reuse.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that the multiplication of a idx*sizeof(element) is reused inside loops
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_ENTITY_X_VEL = 1
  .label OFFSET_STRUCT_ENTITY_SYMBOL = 2
  .label VICII_RASTER = $d012
  .label VICII_BG_COLOR = $d020
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i1 = 2
  .label line = 3
  .label v = 5
    // asm { sei  }
  sei
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::v#2 = -1 [phi:main->main::@1#0] -- vbsz1=vbsc1 
  lda #-1
  sta.z v
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<$19) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$19
  bcc __b2
// Wait for raster refresh
  // main::@3
__b3:
  // [3] if(*VICII_RASTER!=$ff) goto main::@3 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp VICII_RASTER
  bne __b3
  // main::@4
  // [4] *VICII_BG_COLOR = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta VICII_BG_COLOR
  // [5] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // [5] phi main::line#2 = SCREEN [phi:main::@4->main::@5#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z line
  lda #>SCREEN
  sta.z line+1
  // [5] phi main::i1#2 = 0 [phi:main::@4->main::@5#1] -- vbuz1=vbuc1 
  lda #0
  sta.z i1
  // main::@5
__b5:
  // [6] if(main::i1#2<$19) goto main::@6 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i1
  cmp #$19
  bcc __b6
  // main::@7
  // [7] *VICII_BG_COLOR = $f -- _deref_pbuc1=vbuc2 
  lda #$f
  sta VICII_BG_COLOR
  jmp __b3
  // main::@6
__b6:
  // [8] main::$25 = main::i1#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i1
  asl
  // [9] main::$16 = main::$25 + main::i1#2 -- vbuxx=vbuaa_plus_vbuz1 
  clc
  adc.z i1
  tax
  // [10] main::line#2[((signed char *)entities)[main::$16]] = ' ' -- pbuz1_derefidx_(pbsc1_derefidx_vbuxx)=vbuc2 
  // Delete old symbol
  lda #' '
  ldy entities,x
  sta (line),y
  // [11] ((signed char *)entities)[main::$16] = ((signed char *)entities)[main::$16] + ((signed char *)entities+OFFSET_STRUCT_ENTITY_X_VEL)[main::$16] -- pbsc1_derefidx_vbuxx=pbsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuxx 
  // Move by velocity
  lda entities,x
  clc
  adc entities+OFFSET_STRUCT_ENTITY_X_VEL,x
  sta entities,x
  // [12] if(((signed char *)entities)[main::$16]<0) goto main::@9 -- pbsc1_derefidx_vbuxx_lt_0_then_la1 
  lda entities,x
  cmp #0
  bmi __b9
  // main::@10
  // [13] if(((signed char *)entities)[main::$16]<$27+1) goto main::@8 -- pbsc1_derefidx_vbuxx_lt_vbsc2_then_la1 
  lda entities,x
  sec
  sbc #$27+1
  bvc !+
  eor #$80
!:
  bmi __b8
  // main::@9
__b9:
  // [14] main::$8 = - ((signed char *)entities+OFFSET_STRUCT_ENTITY_X_VEL)[main::$16] -- vbsaa=_neg_pbsc1_derefidx_vbuxx 
  lda entities+OFFSET_STRUCT_ENTITY_X_VEL,x
  eor #$ff
  clc
  adc #1
  // [15] ((signed char *)entities+OFFSET_STRUCT_ENTITY_X_VEL)[main::$16] = main::$8 -- pbsc1_derefidx_vbuxx=vbsaa 
  sta entities+OFFSET_STRUCT_ENTITY_X_VEL,x
  // [16] ((signed char *)entities)[main::$16] = ((signed char *)entities)[main::$16] + ((signed char *)entities+OFFSET_STRUCT_ENTITY_X_VEL)[main::$16] -- pbsc1_derefidx_vbuxx=pbsc1_derefidx_vbuxx_plus_pbsc2_derefidx_vbuxx 
  lda entities,x
  clc
  adc entities+OFFSET_STRUCT_ENTITY_X_VEL,x
  sta entities,x
  // main::@8
__b8:
  // [17] main::line#2[((signed char *)entities)[main::$16]] = ((char *)entities+OFFSET_STRUCT_ENTITY_SYMBOL)[main::$16] -- pbuz1_derefidx_(pbsc1_derefidx_vbuxx)=pbuc2_derefidx_vbuxx 
  // Draw symbol
  lda entities+OFFSET_STRUCT_ENTITY_SYMBOL,x
  ldy entities,x
  sta (line),y
  // [18] main::line#1 = main::line#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  // Next line
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [19] main::i1#1 = ++ main::i1#2 -- vbuz1=_inc_vbuz1 
  inc.z i1
  // [5] phi from main::@8 to main::@5 [phi:main::@8->main::@5]
  // [5] phi main::line#2 = main::line#1 [phi:main::@8->main::@5#0] -- register_copy 
  // [5] phi main::i1#2 = main::i1#1 [phi:main::@8->main::@5#1] -- register_copy 
  jmp __b5
  // main::@2
__b2:
  // [20] main::$21 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [21] main::$10 = main::$21 + main::i#2 -- vbuyy=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  tay
  // [22] ((signed char *)entities)[main::$10] = (signed char)main::i#2 -- pbsc1_derefidx_vbuyy=vbsxx 
  txa
  sta entities,y
  // [23] ((signed char *)entities+OFFSET_STRUCT_ENTITY_X_VEL)[main::$10] = main::v#2 -- pbsc1_derefidx_vbuyy=vbsz1 
  lda.z v
  sta entities+OFFSET_STRUCT_ENTITY_X_VEL,y
  // [24] ((char *)entities+OFFSET_STRUCT_ENTITY_SYMBOL)[main::$10] = main::i#2 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta entities+OFFSET_STRUCT_ENTITY_SYMBOL,y
  // [25] main::v#1 = - main::v#2 -- vbsz1=_neg_vbsz1 
  lda.z v
  eor #$ff
  clc
  adc #1
  sta.z v
  // [26] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::v#2 = main::v#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  entities: .fill 3*$19, 0

