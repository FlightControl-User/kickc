  // Commodore 64 PRG executable file
.file [name="font-2x2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Creates a 2x2 font from the system CHARGEN font and compress it by identifying identical chars
  // Global constants and variables

    // constants
  /// RAM in 0xA000, 0xE000 CHAR ROM in 0xD000
  .label PROCPORT_RAM_CHARROM = 1
  /// BASIC in 0xA000, I/O in 0xD000, KERNEL in 0xE000
  .label PROCPORT_BASIC_KERNEL_IO = 7
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The address of the CHARGEN character set
  .label CHARGEN = $d000
  .label SCREEN = $400
  .label FONT_ORIGINAL = $2000
  .label FONT_COMPRESSED = $2800

    // variables

    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(void *str, __register(X) char c, unsigned int num)
memset: {

    // constants
  .const num = $400
  .label str = SCREEN
  .label end = str+num

    // variables

  .label dst = $c
    // [86] phi from memset to memset::@1 [phi:memset->memset::@1]
  // [86] phi memset::dst#2 = (char *)memset::str#0 [phi:memset->memset::@1#0] -- pbuz1=pbuc1 
  lda #<str
  sta.z dst
  lda #>str
  sta.z dst+1
  // memset::@1
__b1:
  // [87] if(memset::dst#2!=memset::end#0) goto memset::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z dst+1
  cmp #>end
  bne __b2
  lda.z dst
  cmp #<end
  bne __b2
  // memset::@return
  // [88] return 
  rts
  // memset::@2
__b2:
  // [89] *memset::dst#2 = memset::c#0 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [90] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [86] phi from memset::@2 to memset::@1 [phi:memset::@2->memset::@1]
  // [86] phi memset::dst#2 = memset::dst#1 [phi:memset::@2->memset::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = (>(SCREEN&$3fff)*4)|(>FONT_COMPRESSED)/4&$f

    // variables

  .label c = $10
  .label x = $11
  .label y = $12
    // asm { sei  }
  // Create 2x2 font from CHARGEN
  sei
  // [1] *PROCPORT = PROCPORT_RAM_CHARROM -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_CHARROM
  sta.z PROCPORT
  // [2] call font_2x2
  // [22] phi from main to font_2x2 [phi:main->font_2x2]
  jsr font_2x2
  // main::@6
  // [3] *PROCPORT = PROCPORT_BASIC_KERNEL_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_BASIC_KERNEL_IO
  sta.z PROCPORT
  // asm { cli  }
  cli
  // [5] call font_compress
// Compress the font finding identical characters
  // [62] phi from main::@6 to font_compress [phi:main::@6->font_compress]
  jsr font_compress
  // [6] phi from main::@6 to main::toD0181 [phi:main::@6->main::toD0181]
  // main::toD0181
  // main::@5
  // [7] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  // Show compressed font
  lda #toD0181_return
  sta D018
  // [8] memset::c#0 = *(FONT_COMPRESSED_MAP+' ') -- vbuxx=_deref_pbuc1 
  ldx FONT_COMPRESSED_MAP+' '
  // [9] call memset
// Clear the screen
  // [85] phi from main::@5 to memset [phi:main::@5->memset]
  jsr memset
  // [10] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [10] phi main::y#4 = 0 [phi:main::@5->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [10] phi main::c#4 = 0 [phi:main::@5->main::@1#1] -- vbuz1=vbuc1 
  sta.z c
  // [10] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [10] phi main::y#4 = main::y#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [10] phi main::c#4 = main::c#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [11] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [11] phi main::x#2 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // [11] phi main::c#2 = main::c#4 [phi:main::@1->main::@2#1] -- register_copy 
  // [11] phi from main::@7 to main::@2 [phi:main::@7->main::@2]
  // [11] phi main::x#2 = main::x#1 [phi:main::@7->main::@2#0] -- register_copy 
  // [11] phi main::c#2 = main::c#1 [phi:main::@7->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [12] show::c#0 = main::c#2
  // [13] show::x#0 = main::x#2 -- vbuxx=vbuz1 
  ldx.z x
  // [14] show::y#0 = main::y#4 -- vbuaa=vbuz1 
  lda.z y
  // [15] call show
  jsr show
  // main::@7
  // [16] main::c#1 = ++ main::c#2 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [17] main::x#1 = ++ main::x#2 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [18] if(main::x#1!=8) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z x
  bne __b2
  // main::@3
  // [19] main::y#1 = ++ main::y#4 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [20] if(main::y#1!=8) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z y
  bne __b1
  // main::@4
__b4:
  // [21] *(SCREEN+$3e7) = ++ *(SCREEN+$3e7) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN+$3e7
  jmp __b4
}

    // code segment
.segment Code
  // show
// Show a 2x2 char on the screen at 2x2-position (x, y) using a font compress mapping
// void show(__zp($e) char c, __register(X) char x, __register(A) char y, char *font_mapping)
show: {

    // constants

    // variables

  .label c = $10
  .label ptr = 7
  .label show__0 = 7
  .label show__1 = 7
  .label show__7 = 7
  .label show__8 = 5
  .label show__9 = 7
    // [91] show::$7 = (unsigned int)show::y#0 -- vwuz1=_word_vbuaa 
  sta.z show__7
  lda #0
  sta.z show__7+1
  // [92] show::$8 = show::$7 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z show__7
  asl
  sta.z show__8
  lda.z show__7+1
  rol
  sta.z show__8+1
  asl.z show__8
  rol.z show__8+1
  // [93] show::$9 = show::$8 + show::$7 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z show__9
  adc.z show__8
  sta.z show__9
  lda.z show__9+1
  adc.z show__8+1
  sta.z show__9+1
  // [94] show::$0 = show::$9 << 4 -- vwuz1=vwuz1_rol_4 
  asl.z show__0
  rol.z show__0+1
  asl.z show__0
  rol.z show__0+1
  asl.z show__0
  rol.z show__0+1
  asl.z show__0
  rol.z show__0+1
  // [95] show::$1 = SCREEN + show::$0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z show__1
  clc
  adc #<SCREEN
  sta.z show__1
  lda.z show__1+1
  adc #>SCREEN
  sta.z show__1+1
  // [96] show::$2 = show::x#0 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [97] show::ptr#0 = show::$1 + show::$2 -- pbuz1=pbuz1_plus_vbuaa 
  clc
  adc.z ptr
  sta.z ptr
  bcc !+
  inc.z ptr+1
!:
  // [98] *show::ptr#0 = FONT_COMPRESSED_MAP[show::c#0] -- _deref_pbuz1=pbuc1_derefidx_vbuz2 
  ldy.z c
  lda FONT_COMPRESSED_MAP,y
  ldy #0
  sta (ptr),y
  // [99] show::$4 = show::c#0 -- vbuxx=vbuz1 
  ldx.z c
  // [100] show::ptr#0[1] = (FONT_COMPRESSED_MAP+$40)[show::$4] -- pbuz1_derefidx_vbuc1=pbuc2_derefidx_vbuxx 
  lda FONT_COMPRESSED_MAP+$40,x
  ldy #1
  sta (ptr),y
  // [101] show::$5 = show::c#0 -- vbuaa=vbuz1 
  txa
  // [102] show::ptr#0[$28] = (FONT_COMPRESSED_MAP+$80)[show::$5] -- pbuz1_derefidx_vbuc1=pbuc2_derefidx_vbuaa 
  tay
  lda FONT_COMPRESSED_MAP+$80,y
  ldy #$28
  sta (ptr),y
  // [103] show::$6 = show::c#0 -- vbuaa=vbuz1 
  txa
  // [104] show::ptr#0[$29] = (FONT_COMPRESSED_MAP+$c0)[show::$6] -- pbuz1_derefidx_vbuc1=pbuc2_derefidx_vbuaa 
  tay
  lda FONT_COMPRESSED_MAP+$c0,y
  ldy #$29
  sta (ptr),y
  // show::@return
  // [105] return 
  rts
}

    // code segment
.segment Code
  // font_2x2
// Create a 2x2-font by doubling all pixels of the 64 first chars
// void font_2x2(char *font_original, char *font_2x2)
font_2x2: {

    // constants

    // variables

  .label c = 4
  .label font_2x2__5 = 7
  .label font_2x2__7 = 7
  .label glyph_bits = 9
  .label glyph_bits_2x2 = 7
  .label l = $a
  .label l2 = $b
  .label next_2x2 = 5
  .label next_2x2_left = 5
  .label next_2x2_left_1 = $c
  .label next_2x2_right = 2
  .label next_original = $e
    // [23] phi from font_2x2 to font_2x2::@1 [phi:font_2x2->font_2x2::@1]
  // [23] phi font_2x2::c#11 = 0 [phi:font_2x2->font_2x2::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z c
  // [23] phi font_2x2::next_original#4 = CHARGEN [phi:font_2x2->font_2x2::@1#1] -- pbuz1=pbuc1 
  lda #<CHARGEN
  sta.z next_original
  lda #>CHARGEN
  sta.z next_original+1
  // [23] phi font_2x2::next_2x2_left#0 = FONT_ORIGINAL [phi:font_2x2->font_2x2::@1#2] -- pbuz1=pbuc1 
  lda #<FONT_ORIGINAL
  sta.z next_2x2_left
  lda #>FONT_ORIGINAL
  sta.z next_2x2_left+1
  // [23] phi from font_2x2::@9 to font_2x2::@1 [phi:font_2x2::@9->font_2x2::@1]
  // [23] phi font_2x2::c#11 = font_2x2::c#1 [phi:font_2x2::@9->font_2x2::@1#0] -- register_copy 
  // [23] phi font_2x2::next_original#4 = font_2x2::next_original#1 [phi:font_2x2::@9->font_2x2::@1#1] -- register_copy 
  // [23] phi font_2x2::next_2x2_left#0 = font_2x2::next_2x2#1 [phi:font_2x2::@9->font_2x2::@1#2] -- register_copy 
  // font_2x2::@1
__b1:
  // [24] font_2x2::next_2x2_right#0 = font_2x2::next_2x2_left#0 + (unsigned int)$40*8 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z next_2x2_left
  clc
  adc #<$40*8
  sta.z next_2x2_right
  lda.z next_2x2_left+1
  adc #>$40*8
  sta.z next_2x2_right+1
  // [25] font_2x2::next_2x2_left#10 = font_2x2::next_2x2_left#0 -- pbuz1=pbuz2 
  lda.z next_2x2_left
  sta.z next_2x2_left_1
  lda.z next_2x2_left+1
  sta.z next_2x2_left_1+1
  // [26] phi from font_2x2::@1 to font_2x2::@2 [phi:font_2x2::@1->font_2x2::@2]
  // [26] phi font_2x2::next_2x2_right#7 = font_2x2::next_2x2_right#0 [phi:font_2x2::@1->font_2x2::@2#0] -- register_copy 
  // [26] phi font_2x2::l2#8 = 0 [phi:font_2x2::@1->font_2x2::@2#1] -- vbuz1=vbuc1 
  lda #0
  sta.z l2
  // [26] phi font_2x2::next_2x2_left#7 = font_2x2::next_2x2_left#10 [phi:font_2x2::@1->font_2x2::@2#2] -- register_copy 
  // [26] phi font_2x2::l#2 = 0 [phi:font_2x2::@1->font_2x2::@2#3] -- vbuz1=vbuc1 
  sta.z l
  // [26] phi from font_2x2::@8 to font_2x2::@2 [phi:font_2x2::@8->font_2x2::@2]
  // [26] phi font_2x2::next_2x2_right#7 = font_2x2::next_2x2_right#8 [phi:font_2x2::@8->font_2x2::@2#0] -- register_copy 
  // [26] phi font_2x2::l2#8 = font_2x2::l2#9 [phi:font_2x2::@8->font_2x2::@2#1] -- register_copy 
  // [26] phi font_2x2::next_2x2_left#7 = font_2x2::next_2x2_left#8 [phi:font_2x2::@8->font_2x2::@2#2] -- register_copy 
  // [26] phi font_2x2::l#2 = font_2x2::l#1 [phi:font_2x2::@8->font_2x2::@2#3] -- register_copy 
  // font_2x2::@2
__b2:
  // [27] font_2x2::glyph_bits#0 = font_2x2::next_original#4[font_2x2::l#2] -- vbuz1=pbuz2_derefidx_vbuz3 
  ldy.z l
  lda (next_original),y
  sta.z glyph_bits
  // [28] phi from font_2x2::@2 to font_2x2::@3 [phi:font_2x2::@2->font_2x2::@3]
  // [28] phi font_2x2::b#2 = 0 [phi:font_2x2::@2->font_2x2::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [28] phi font_2x2::glyph_bits_2x2#3 = 0 [phi:font_2x2::@2->font_2x2::@3#1] -- vwuz1=vwuc1 
  tya
  sta.z glyph_bits_2x2
  sta.z glyph_bits_2x2+1
  // [28] phi font_2x2::glyph_bits#2 = font_2x2::glyph_bits#0 [phi:font_2x2::@2->font_2x2::@3#2] -- register_copy 
  // [28] phi from font_2x2::@5 to font_2x2::@3 [phi:font_2x2::@5->font_2x2::@3]
  // [28] phi font_2x2::b#2 = font_2x2::b#1 [phi:font_2x2::@5->font_2x2::@3#0] -- register_copy 
  // [28] phi font_2x2::glyph_bits_2x2#3 = font_2x2::glyph_bits_2x2#2 [phi:font_2x2::@5->font_2x2::@3#1] -- register_copy 
  // [28] phi font_2x2::glyph_bits#2 = font_2x2::glyph_bits#1 [phi:font_2x2::@5->font_2x2::@3#2] -- register_copy 
  // font_2x2::@3
__b3:
  // [29] font_2x2::$1 = font_2x2::glyph_bits#2 & $80 -- vbuaa=vbuz1_band_vbuc1 
  lda #$80
  and.z glyph_bits
  // [30] if(0!=font_2x2::$1) goto font_2x2::@4 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b4
  // [32] phi from font_2x2::@3 to font_2x2::@5 [phi:font_2x2::@3->font_2x2::@5]
  // [32] phi font_2x2::glyph_bit#0 = 0 [phi:font_2x2::@3->font_2x2::@5#0] -- vbuxx=vbuc1 
  ldx #0
  jmp __b5
  // [31] phi from font_2x2::@3 to font_2x2::@4 [phi:font_2x2::@3->font_2x2::@4]
  // font_2x2::@4
__b4:
  // [32] phi from font_2x2::@4 to font_2x2::@5 [phi:font_2x2::@4->font_2x2::@5]
  // [32] phi font_2x2::glyph_bit#0 = 1 [phi:font_2x2::@4->font_2x2::@5#0] -- vbuxx=vbuc1 
  ldx #1
  // font_2x2::@5
__b5:
  // [33] font_2x2::$5 = font_2x2::glyph_bits_2x2#3 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z font_2x2__5
  rol.z font_2x2__5+1
  // [34] font_2x2::glyph_bits_2x2#1 = font_2x2::$5 | font_2x2::glyph_bit#0 -- vwuz1=vwuz1_bor_vbuxx 
  txa
  ora.z glyph_bits_2x2
  sta.z glyph_bits_2x2
  // [35] font_2x2::$7 = font_2x2::glyph_bits_2x2#1 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z font_2x2__7
  rol.z font_2x2__7+1
  // [36] font_2x2::glyph_bits_2x2#2 = font_2x2::$7 | font_2x2::glyph_bit#0 -- vwuz1=vwuz1_bor_vbuxx 
  txa
  ora.z glyph_bits_2x2
  sta.z glyph_bits_2x2
  // [37] font_2x2::glyph_bits#1 = font_2x2::glyph_bits#2 << 1 -- vbuz1=vbuz1_rol_1 
  // Move to next bit
  asl.z glyph_bits
  // [38] font_2x2::b#1 = ++ font_2x2::b#2 -- vbuyy=_inc_vbuyy 
  iny
  // [39] if(font_2x2::b#1!=8) goto font_2x2::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #8
  bne __b3
  // font_2x2::@6
  // [40] font_2x2::$10 = byte1  font_2x2::glyph_bits_2x2#2 -- vbuaa=_byte1_vwuz1 
  lda.z glyph_bits_2x2+1
  // [41] font_2x2::next_2x2_left#7[font_2x2::l2#8] = font_2x2::$10 -- pbuz1_derefidx_vbuz2=vbuaa 
  // Put the generated 2x2-line into the 2x2-font twice
  ldy.z l2
  sta (next_2x2_left_1),y
  // [42] font_2x2::$11 = font_2x2::l2#8 + 1 -- vbuyy=vbuz1_plus_1 
  iny
  // [43] font_2x2::$12 = byte1  font_2x2::glyph_bits_2x2#2 -- vbuaa=_byte1_vwuz1 
  // [44] font_2x2::next_2x2_left#7[font_2x2::$11] = font_2x2::$12 -- pbuz1_derefidx_vbuyy=vbuaa 
  sta (next_2x2_left_1),y
  // [45] font_2x2::$13 = byte0  font_2x2::glyph_bits_2x2#2 -- vbuaa=_byte0_vwuz1 
  lda.z glyph_bits_2x2
  // [46] font_2x2::next_2x2_right#7[font_2x2::l2#8] = font_2x2::$13 -- pbuz1_derefidx_vbuz2=vbuaa 
  ldy.z l2
  sta (next_2x2_right),y
  // [47] font_2x2::$14 = font_2x2::l2#8 + 1 -- vbuyy=vbuz1_plus_1 
  iny
  // [48] font_2x2::$15 = byte0  font_2x2::glyph_bits_2x2#2 -- vbuaa=_byte0_vwuz1 
  // [49] font_2x2::next_2x2_right#7[font_2x2::$14] = font_2x2::$15 -- pbuz1_derefidx_vbuyy=vbuaa 
  sta (next_2x2_right),y
  // [50] font_2x2::l2#1 = font_2x2::l2#8 + 2 -- vbuz1=vbuz1_plus_2 
  lda.z l2
  clc
  adc #2
  sta.z l2
  // [51] if(font_2x2::l2#1!=8) goto font_2x2::@8 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z l2
  bne __b8
  // font_2x2::@7
  // [52] font_2x2::next_2x2_left#1 = font_2x2::next_2x2_left#0 + (unsigned int)$80*8 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z next_2x2_left
  clc
  adc #<$80*8
  sta.z next_2x2_left_1
  lda.z next_2x2_left+1
  adc #>$80*8
  sta.z next_2x2_left_1+1
  // [53] font_2x2::next_2x2_right#1 = font_2x2::next_2x2_left#0 + (unsigned int)$c0*8 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z next_2x2_left
  clc
  adc #<$c0*8
  sta.z next_2x2_right
  lda.z next_2x2_left+1
  adc #>$c0*8
  sta.z next_2x2_right+1
  // [54] phi from font_2x2::@7 to font_2x2::@8 [phi:font_2x2::@7->font_2x2::@8]
  // [54] phi font_2x2::next_2x2_right#8 = font_2x2::next_2x2_right#1 [phi:font_2x2::@7->font_2x2::@8#0] -- register_copy 
  // [54] phi font_2x2::l2#9 = 0 [phi:font_2x2::@7->font_2x2::@8#1] -- vbuz1=vbuc1 
  lda #0
  sta.z l2
  // [54] phi font_2x2::next_2x2_left#8 = font_2x2::next_2x2_left#1 [phi:font_2x2::@7->font_2x2::@8#2] -- register_copy 
  // [54] phi from font_2x2::@6 to font_2x2::@8 [phi:font_2x2::@6->font_2x2::@8]
  // [54] phi font_2x2::next_2x2_right#8 = font_2x2::next_2x2_right#7 [phi:font_2x2::@6->font_2x2::@8#0] -- register_copy 
  // [54] phi font_2x2::l2#9 = font_2x2::l2#1 [phi:font_2x2::@6->font_2x2::@8#1] -- register_copy 
  // [54] phi font_2x2::next_2x2_left#8 = font_2x2::next_2x2_left#7 [phi:font_2x2::@6->font_2x2::@8#2] -- register_copy 
  // font_2x2::@8
__b8:
  // [55] font_2x2::l#1 = ++ font_2x2::l#2 -- vbuz1=_inc_vbuz1 
  inc.z l
  // [56] if(font_2x2::l#1!=8) goto font_2x2::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z l
  bne __b2
  // font_2x2::@9
  // [57] font_2x2::next_2x2#1 = font_2x2::next_2x2_left#0 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  clc
  adc.z next_2x2
  sta.z next_2x2
  bcc !+
  inc.z next_2x2+1
!:
  // [58] font_2x2::next_original#1 = font_2x2::next_original#4 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z next_original
  sta.z next_original
  bcc !+
  inc.z next_original+1
!:
  // [59] font_2x2::c#1 = ++ font_2x2::c#11 -- vbuz1=_inc_vbuz1 
  inc.z c
  // [60] if(font_2x2::c#1!=$40) goto font_2x2::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$40
  cmp.z c
  beq !__b1+
  jmp __b1
!__b1:
  // font_2x2::@return
  // [61] return 
  rts
}

    // code segment
.segment Code
  // font_compress
// Compress a font finding identical characters
// The compressed font is put into font_compressed and the compress_mapping is updated
// so that compress_mapping[c] points to the char in font_compressed that is identical to char c in font_original
// Returns the size of the compressed font (in chars)
// __register(X) char font_compress(char *font_original, char *font_compressed, char *compress_mapping)
font_compress: {

    // constants

    // variables

  .label font_size = 4
  .label i = $a
  .label next_compressed = $e
  .label next_original = 5
    // [63] phi from font_compress to font_compress::@1 [phi:font_compress->font_compress::@1]
  // [63] phi font_compress::next_compressed#4 = FONT_COMPRESSED [phi:font_compress->font_compress::@1#0] -- pbuz1=pbuc1 
  lda #<FONT_COMPRESSED
  sta.z next_compressed
  lda #>FONT_COMPRESSED
  sta.z next_compressed+1
  // [63] phi font_compress::i#4 = 0 [phi:font_compress->font_compress::@1#1] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [63] phi font_compress::font_size#2 = 0 [phi:font_compress->font_compress::@1#2] -- vbuz1=vbuc1 
  sta.z font_size
  // [63] phi font_compress::next_original#2 = FONT_ORIGINAL [phi:font_compress->font_compress::@1#3] -- pbuz1=pbuc1 
  lda #<FONT_ORIGINAL
  sta.z next_original
  lda #>FONT_ORIGINAL
  sta.z next_original+1
  // font_compress::@1
__b1:
  // [64] font_find::glyph#0 = font_compress::next_original#2
  // [65] font_find::font_size#0 = font_compress::font_size#2
  // [66] call font_find
// Look for the char in font_compressed
  // [106] phi from font_compress::@1 to font_find [phi:font_compress::@1->font_find]
  jsr font_find
  // [67] font_find::return#0 = font_find::return#3 -- vbuaa=vbuxx 
  txa
  // font_compress::@5
  // [68] font_compress::found#0 = font_find::return#0
  // [69] if(font_compress::found#0!=$ff) goto font_compress::@7 -- vbuaa_neq_vbuc1_then_la1 
  cmp #$ff
  bne __b7
  // [70] phi from font_compress::@5 to font_compress::@3 [phi:font_compress::@5->font_compress::@3]
  // [70] phi font_compress::l#2 = 0 [phi:font_compress::@5->font_compress::@3#0] -- vbuyy=vbuc1 
  ldy #0
// Glyph not found - create it
  // [70] phi from font_compress::@3 to font_compress::@3 [phi:font_compress::@3->font_compress::@3]
  // [70] phi font_compress::l#2 = font_compress::l#1 [phi:font_compress::@3->font_compress::@3#0] -- register_copy 
  // font_compress::@3
__b3:
  // [71] font_compress::next_compressed#4[font_compress::l#2] = font_compress::next_original#2[font_compress::l#2] -- pbuz1_derefidx_vbuyy=pbuz2_derefidx_vbuyy 
  lda (next_original),y
  sta (next_compressed),y
  // [72] font_compress::l#1 = ++ font_compress::l#2 -- vbuyy=_inc_vbuyy 
  iny
  // [73] if(font_compress::l#1!=8) goto font_compress::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #8
  bne __b3
  // font_compress::@4
  // [74] font_compress::next_compressed#1 = font_compress::next_compressed#4 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z next_compressed
  sta.z next_compressed
  bcc !+
  inc.z next_compressed+1
!:
  // [75] font_compress::font_size#1 = ++ font_compress::font_size#2 -- vbuxx=_inc_vbuz1 
  ldx.z font_size
  inx
  // [76] font_compress::found#3 = font_compress::font_size#2 -- vbuaa=vbuz1 
  lda.z font_size
  // [77] phi from font_compress::@4 font_compress::@7 to font_compress::@2 [phi:font_compress::@4/font_compress::@7->font_compress::@2]
  // [77] phi font_compress::next_compressed#7 = font_compress::next_compressed#1 [phi:font_compress::@4/font_compress::@7->font_compress::@2#0] -- register_copy 
  // [77] phi font_compress::return#1 = font_compress::font_size#1 [phi:font_compress::@4/font_compress::@7->font_compress::@2#1] -- register_copy 
  // [77] phi font_compress::found#2 = font_compress::found#3 [phi:font_compress::@4/font_compress::@7->font_compress::@2#2] -- register_copy 
  // font_compress::@2
__b2:
  // [78] FONT_COMPRESSED_MAP[font_compress::i#4] = font_compress::found#2 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta FONT_COMPRESSED_MAP,y
  // [79] font_compress::next_original#1 = font_compress::next_original#2 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z next_original
  sta.z next_original
  bcc !+
  inc.z next_original+1
!:
  // [80] font_compress::i#1 = ++ font_compress::i#4 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [81] if(font_compress::i#1!=0) goto font_compress::@6 -- vbuz1_neq_0_then_la1 
  lda.z i
  bne __b6
  // font_compress::@return
  // [82] return 
  rts
  // font_compress::@6
__b6:
  // [83] font_compress::font_size#9 = font_compress::return#1 -- vbuz1=vbuxx 
  stx.z font_size
  // [63] phi from font_compress::@6 to font_compress::@1 [phi:font_compress::@6->font_compress::@1]
  // [63] phi font_compress::next_compressed#4 = font_compress::next_compressed#7 [phi:font_compress::@6->font_compress::@1#0] -- register_copy 
  // [63] phi font_compress::i#4 = font_compress::i#1 [phi:font_compress::@6->font_compress::@1#1] -- register_copy 
  // [63] phi font_compress::font_size#2 = font_compress::font_size#9 [phi:font_compress::@6->font_compress::@1#2] -- register_copy 
  // [63] phi font_compress::next_original#2 = font_compress::next_original#1 [phi:font_compress::@6->font_compress::@1#3] -- register_copy 
  jmp __b1
  // font_compress::@7
__b7:
  // [84] font_compress::return#5 = font_compress::font_size#2 -- vbuxx=vbuz1 
  ldx.z font_size
  jmp __b2
}

    // code segment
.segment Code
  // font_find
// Look for a glyph within a font
// Only looks at the first font_size glyphs
// Returns the index of the glyph within the font. Returns 0xff if the glyph is not found.
// __register(X) char font_find(__zp(4) char *glyph, __zp(2) char *font, __zp(9) char font_size)
font_find: {

    // constants

    // variables

  .label font = 2
  .label font_size = 4
  .label glyph = 5
    // [107] phi from font_find to font_find::@1 [phi:font_find->font_find::@1]
  // [107] phi font_find::font#4 = FONT_COMPRESSED [phi:font_find->font_find::@1#0] -- pbuz1=pbuc1 
  lda #<FONT_COMPRESSED
  sta.z font
  lda #>FONT_COMPRESSED
  sta.z font+1
  // [107] phi font_find::i#2 = 0 [phi:font_find->font_find::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // font_find::@1
__b1:
  // [108] if(font_find::i#2<font_find::font_size#0) goto font_find::@2 -- vbuxx_lt_vbuz1_then_la1 
  cpx.z font_size
  bcc __b6
  // [109] phi from font_find::@1 to font_find::@return [phi:font_find::@1->font_find::@return]
  // [109] phi font_find::return#3 = $ff [phi:font_find::@1->font_find::@return#0] -- vbuxx=vbuc1 
  ldx #$ff
  // font_find::@return
  // [110] return 
  rts
  // [111] phi from font_find::@1 to font_find::@2 [phi:font_find::@1->font_find::@2]
__b6:
  // [111] phi font_find::l#2 = 0 [phi:font_find::@1->font_find::@2#0] -- vbuyy=vbuc1 
  ldy #0
  // [111] phi from font_find::@3 to font_find::@2 [phi:font_find::@3->font_find::@2]
  // [111] phi font_find::l#2 = font_find::l#1 [phi:font_find::@3->font_find::@2#0] -- register_copy 
  // font_find::@2
__b2:
  // [112] if(font_find::glyph#0[font_find::l#2]==font_find::font#4[font_find::l#2]) goto font_find::@3 -- pbuz1_derefidx_vbuyy_eq_pbuz2_derefidx_vbuyy_then_la1 
  lda (glyph),y
  cmp (font),y
  beq __b3
  // [115] phi from font_find::@2 to font_find::@4 [phi:font_find::@2->font_find::@4]
  // [115] phi font_find::found#2 = 0 [phi:font_find::@2->font_find::@4#0] -- vbuaa=vbuc1 
  lda #0
  jmp __b4
  // font_find::@3
__b3:
  // [113] font_find::l#1 = ++ font_find::l#2 -- vbuyy=_inc_vbuyy 
  iny
  // [114] if(font_find::l#1!=8) goto font_find::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #8
  bne __b2
  // [115] phi from font_find::@3 to font_find::@4 [phi:font_find::@3->font_find::@4]
  // [115] phi font_find::found#2 = 1 [phi:font_find::@3->font_find::@4#0] -- vbuaa=vbuc1 
  lda #1
  // font_find::@4
__b4:
  // [116] if(0==font_find::found#2) goto font_find::@5 -- 0_eq_vbuaa_then_la1 
  cmp #0
  beq __b5
  // [109] phi from font_find::@4 to font_find::@return [phi:font_find::@4->font_find::@return]
  // [109] phi font_find::return#3 = font_find::i#2 [phi:font_find::@4->font_find::@return#0] -- register_copy 
  rts
  // font_find::@5
__b5:
  // [117] font_find::font#1 = font_find::font#4 + 8 -- pbuz1=pbuz1_plus_vbuc1 
  lda #8
  clc
  adc.z font
  sta.z font
  bcc !+
  inc.z font+1
!:
  // [118] font_find::i#1 = ++ font_find::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [107] phi from font_find::@5 to font_find::@1 [phi:font_find::@5->font_find::@1]
  // [107] phi font_find::font#4 = font_find::font#1 [phi:font_find::@5->font_find::@1#0] -- register_copy 
  // [107] phi font_find::i#2 = font_find::i#1 [phi:font_find::@5->font_find::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  .align $100
  FONT_COMPRESSED_MAP: .fill $100, 0

