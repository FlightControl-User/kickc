  // Commodore 64 PRG executable file
.file [name="font-hex-show.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Shows a font where each char contains the number of the char (00-ff)
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  .label SCREEN = $400
  .label CHARSET = $2000

    // variables

    // code segment
.segment Code
  // init_font_hex
// Make charset from proto chars
// void init_font_hex(__zp(5) char *charset)
init_font_hex: {

    // constants

    // variables

  .label proto_lo = 2
  .label charset = 4
  .label proto_hi = 6
  .label init_font_hex__0 = 8
  .label c = 9
  .label idx = $a
  .label c1 = $b
    // [10] phi from init_font_hex to init_font_hex::@1 [phi:init_font_hex->init_font_hex::@1]
  // [10] phi init_font_hex::c#6 = 0 [phi:init_font_hex->init_font_hex::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c
  // [10] phi init_font_hex::proto_hi#6 = FONT_HEX_PROTO [phi:init_font_hex->init_font_hex::@1#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_hi
  lda #>FONT_HEX_PROTO
  sta.z proto_hi+1
  // [10] phi init_font_hex::charset#5 = CHARSET [phi:init_font_hex->init_font_hex::@1#2] -- pbuz1=pbuc1 
  lda #<CHARSET
  sta.z charset
  lda #>CHARSET
  sta.z charset+1
  // [10] phi from init_font_hex::@5 to init_font_hex::@1 [phi:init_font_hex::@5->init_font_hex::@1]
  // [10] phi init_font_hex::c#6 = init_font_hex::c#1 [phi:init_font_hex::@5->init_font_hex::@1#0] -- register_copy 
  // [10] phi init_font_hex::proto_hi#6 = init_font_hex::proto_hi#1 [phi:init_font_hex::@5->init_font_hex::@1#1] -- register_copy 
  // [10] phi init_font_hex::charset#5 = init_font_hex::charset#0 [phi:init_font_hex::@5->init_font_hex::@1#2] -- register_copy 
  // init_font_hex::@1
__b1:
  // [11] phi from init_font_hex::@1 to init_font_hex::@2 [phi:init_font_hex::@1->init_font_hex::@2]
  // [11] phi init_font_hex::c1#4 = 0 [phi:init_font_hex::@1->init_font_hex::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c1
  // [11] phi init_font_hex::proto_lo#4 = FONT_HEX_PROTO [phi:init_font_hex::@1->init_font_hex::@2#1] -- pbuz1=pbuc1 
  lda #<FONT_HEX_PROTO
  sta.z proto_lo
  lda #>FONT_HEX_PROTO
  sta.z proto_lo+1
  // [11] phi init_font_hex::charset#2 = init_font_hex::charset#5 [phi:init_font_hex::@1->init_font_hex::@2#2] -- register_copy 
  // [11] phi from init_font_hex::@4 to init_font_hex::@2 [phi:init_font_hex::@4->init_font_hex::@2]
  // [11] phi init_font_hex::c1#4 = init_font_hex::c1#1 [phi:init_font_hex::@4->init_font_hex::@2#0] -- register_copy 
  // [11] phi init_font_hex::proto_lo#4 = init_font_hex::proto_lo#1 [phi:init_font_hex::@4->init_font_hex::@2#1] -- register_copy 
  // [11] phi init_font_hex::charset#2 = init_font_hex::charset#0 [phi:init_font_hex::@4->init_font_hex::@2#2] -- register_copy 
  // init_font_hex::@2
__b2:
  // [12] *init_font_hex::charset#2 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (charset),y
  // [13] phi from init_font_hex::@2 to init_font_hex::@3 [phi:init_font_hex::@2->init_font_hex::@3]
  // [13] phi init_font_hex::idx#5 = 1 [phi:init_font_hex::@2->init_font_hex::@3#0] -- vbuz1=vbuc1 
  lda #1
  sta.z idx
  // [13] phi init_font_hex::i#2 = 0 [phi:init_font_hex::@2->init_font_hex::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [13] phi from init_font_hex::@3 to init_font_hex::@3 [phi:init_font_hex::@3->init_font_hex::@3]
  // [13] phi init_font_hex::idx#5 = init_font_hex::idx#2 [phi:init_font_hex::@3->init_font_hex::@3#0] -- register_copy 
  // [13] phi init_font_hex::i#2 = init_font_hex::i#1 [phi:init_font_hex::@3->init_font_hex::@3#1] -- register_copy 
  // init_font_hex::@3
__b3:
  // [14] init_font_hex::$0 = init_font_hex::proto_hi#6[init_font_hex::i#2] << 4 -- vbuz1=pbuz2_derefidx_vbuxx_rol_4 
  txa
  tay
  lda (proto_hi),y
  asl
  asl
  asl
  asl
  sta.z init_font_hex__0
  // [15] init_font_hex::$1 = init_font_hex::proto_lo#4[init_font_hex::i#2] << 1 -- vbuaa=pbuz1_derefidx_vbuxx_rol_1 
  txa
  tay
  lda (proto_lo),y
  asl
  // [16] init_font_hex::$2 = init_font_hex::$0 | init_font_hex::$1 -- vbuaa=vbuz1_bor_vbuaa 
  ora.z init_font_hex__0
  // [17] init_font_hex::charset#2[init_font_hex::idx#5] = init_font_hex::$2 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z idx
  sta (charset),y
  // [18] init_font_hex::idx#2 = ++ init_font_hex::idx#5 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [19] init_font_hex::i#1 = ++ init_font_hex::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [20] if(init_font_hex::i#1!=5) goto init_font_hex::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #5
  bne __b3
  // init_font_hex::@4
  // [21] init_font_hex::charset#2[init_font_hex::idx#2] = 0 -- pbuz1_derefidx_vbuz2=vbuc1 
  lda #0
  ldy.z idx
  sta (charset),y
  // [22] init_font_hex::idx#3 = ++ init_font_hex::idx#2 -- vbuyy=_inc_vbuz1 
  iny
  // [23] init_font_hex::charset#2[init_font_hex::idx#3] = 0 -- pbuz1_derefidx_vbuyy=vbuc1 
  sta (charset),y
  // [24] init_font_hex::proto_lo#1 = init_font_hex::proto_lo#4 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_lo
  sta.z proto_lo
  bcc !+
  inc.z proto_lo+1
!:
  // [25] init_font_hex::charset#0 = init_font_hex::charset#2 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z charset
  sta.z charset
  bcc !+
  inc.z charset+1
!:
  // [26] init_font_hex::c1#1 = ++ init_font_hex::c1#4 -- vbuz1=_inc_vbuz1 
  inc.z c1
  // [27] if(init_font_hex::c1#1!=$10) goto init_font_hex::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c1
  bne __b2
  // init_font_hex::@5
  // [28] init_font_hex::proto_hi#1 = init_font_hex::proto_hi#6 + 5 -- pbuz1=pbuz1_plus_vbuc1 
  lda #5
  clc
  adc.z proto_hi
  sta.z proto_hi
  bcc !+
  inc.z proto_hi+1
!:
  // [29] init_font_hex::c#1 = ++ init_font_hex::c#6 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [30] if(init_font_hex::c#1!=$10) goto init_font_hex::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$10
  cmp.z c
  bne __b1
  // init_font_hex::@return
  // [31] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = (>(SCREEN&$3fff)*4)|(>CHARSET)/4&$f

    // variables

    // [1] phi from main to main::toD0181 [phi:main->main::toD0181]
  // main::toD0181
  // main::@2
  // [2] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [3] call init_font_hex
  // [9] phi from main::@2 to init_font_hex [phi:main::@2->init_font_hex]
  jsr init_font_hex
  // [4] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [4] phi main::c#2 = 0 [phi:main::@2->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// Show all chars on screen
  // [4] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [4] phi main::c#2 = main::c#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [5] SCREEN[main::c#2] = main::c#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // [6] main::c#1 = ++ main::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::c#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Bit patterns for symbols 0-f (3x5 pixels) used in font hex
  FONT_HEX_PROTO: .byte 2, 5, 5, 5, 2, 6, 2, 2, 2, 7, 6, 1, 2, 4, 7, 6, 1, 2, 1, 6, 5, 5, 7, 1, 1, 7, 4, 6, 1, 6, 3, 4, 6, 5, 2, 7, 1, 1, 1, 1, 2, 5, 2, 5, 2, 2, 5, 3, 1, 1, 2, 5, 7, 5, 5, 6, 5, 6, 5, 6, 2, 5, 4, 5, 2, 6, 5, 5, 5, 6, 7, 4, 6, 4, 7, 7, 4, 6, 4, 4

