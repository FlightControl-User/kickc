  // Commodore 16 / Plus/4 executable PRG file
.file [name="plus4-randomwalk.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$1001]
.segmentdef Code [start=$100d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Random walk with color fading for Commodore Plus/4 / C16
/// @file
/// Plus/4 / Commodore 16 registers and memory layout
///
/// http://zimmers.net/anonftp/pub/cbm/schematics/computers/plus4/264_Hardware_Spec.pdf
/// http://www.zimmers.net/anonftp/pub/cbm/schematics/computers/plus4/Plus_4_Technical_Docs.pdf
/// http://personalpages.tds.net/~rcarlsen/cbm/c16/C16_Service_Manual_314001-03_(1984_Oct).pdf
/// https://www.floodgap.com/retrobits/ckb/secret/264memory.txt
/// @file
/// The MOS 7360/8360 TED chip used for graphics and sound in Plus/4 and Commodore 16
///
/// https://www.karlstechnology.com/commodore/TED7360-datasheet.pdf
/// http://mclauchlan.site.net.au/scott/C=Hacking/C-Hacking12/gfx.html
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS7360_TED_BG_COLOR = $15
  .label OFFSET_STRUCT_MOS7360_TED_BORDER_COLOR = $19
  .label OFFSET_STRUCT_MOS7360_TED_RASTER_LO = $1d
  /// Default address of screen luminance/color matrix
  .label DEFAULT_COLORRAM = $800
  /// Default address of screen character matrix
  .label DEFAULT_SCREEN = $c00
  /// The TED chip controlling video and sound on the Plus/4 and Commodore 16
  .label TED = $ff00

    // variables

  .label rand_state = 0
    // code segment
.segment Code
  // memset
// Copies the character c (an unsigned char) to the first num characters of the object pointed to by the argument str.
// void * memset(__zp(2) void *str, __register(X) char c, unsigned int num)
memset: {

    // constants

    // variables

  .label dst = 2
  .label end = 4
  .label str = 2
    // memset::@1
  // [50] memset::end#0 = (char *)memset::str#4 + $3e8 -- pbuz1=pbuz2_plus_vwuc1 
  lda.z str
  clc
  adc #<$3e8
  sta.z end
  lda.z str+1
  adc #>$3e8
  sta.z end+1
  // [51] memset::dst#4 = (char *)memset::str#4
  // [52] phi from memset::@1 memset::@3 to memset::@2 [phi:memset::@1/memset::@3->memset::@2]
  // [52] phi memset::dst#2 = memset::dst#4 [phi:memset::@1/memset::@3->memset::@2#0] -- register_copy 
  // memset::@2
__b2:
  // [53] if(memset::dst#2!=memset::end#0) goto memset::@3 -- pbuz1_neq_pbuz2_then_la1 
  lda.z dst+1
  cmp.z end+1
  bne __b3
  lda.z dst
  cmp.z end
  bne __b3
  // memset::@return
  // [54] return 
  rts
  // memset::@3
__b3:
  // [55] *memset::dst#2 = memset::c#5 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (dst),y
  // [56] memset::dst#1 = ++ memset::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // rand
// Returns a pseudo-random number in the range of 0 to RAND_MAX (65535)
// Uses an xorshift pseudorandom number generator that hits all different values
// Information https://en.wikipedia.org/wiki/Xorshift
// Source http://www.retroprogramming.com/2017/07/xorshift-pseudorandom-numbers-in-z80.html
// __zp($b) unsigned int rand()
rand: {

    // constants

    // variables

  .label rand__0 = 4
  .label rand__1 = 6
  .label rand__2 = 8
  .label return = $a
    // [57] rand::$0 = rand_state << 7 -- vwuz1=vwuz2_rol_7 
  lda.z rand_state+1
  lsr
  lda.z rand_state
  ror
  sta.z rand__0+1
  lda #0
  ror
  sta.z rand__0
  // [58] rand_state = rand_state ^ rand::$0 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z rand_state
  eor.z rand__0
  sta.z rand_state
  lda.z rand_state+1
  eor.z rand__0+1
  sta.z rand_state+1
  // [59] rand::$1 = rand_state >> 9 -- vwuz1=vwuz2_ror_9 
  lsr
  sta.z rand__1
  lda #0
  sta.z rand__1+1
  // [60] rand_state = rand_state ^ rand::$1 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z rand_state
  eor.z rand__1
  sta.z rand_state
  lda.z rand_state+1
  eor.z rand__1+1
  sta.z rand_state+1
  // [61] rand::$2 = rand_state << 8 -- vwuz1=vwuz2_rol_8 
  lda.z rand_state
  sta.z rand__2+1
  lda #0
  sta.z rand__2
  // [62] rand_state = rand_state ^ rand::$2 -- vwuz1=vwuz1_bxor_vwuz2 
  lda.z rand_state
  eor.z rand__2
  sta.z rand_state
  lda.z rand_state+1
  eor.z rand__2+1
  sta.z rand_state+1
  // [63] rand::return#0 = rand_state -- vwuz1=vwuz2 
  lda.z rand_state
  sta.z return
  lda.z rand_state+1
  sta.z return+1
  // rand::@return
  // [64] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__10 = $a
  .label main__24 = 2
  .label main__29 = $c
  .label main__3 = 2
  .label main__30 = 2
  .label main__6 = $e
  .label main__8 = 2
  .label offset = 2
  .label y = $10
    // [6] call memset
  // [49] phi from main to memset [phi:main->memset]
  // [49] phi memset::c#5 = $a0 [phi:main->memset#0] -- vbuxx=vbuc1 
  ldx #$a0
  // [49] phi memset::str#4 = (void *)DEFAULT_SCREEN [phi:main->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_SCREEN
  sta.z memset.str
  lda #>DEFAULT_SCREEN
  sta.z memset.str+1
  jsr memset
  // [7] phi from main to main::@10 [phi:main->main::@10]
  // main::@10
  // [8] call memset
  // [49] phi from main::@10 to memset [phi:main::@10->memset]
  // [49] phi memset::c#5 = 0 [phi:main::@10->memset#0] -- vbuxx=vbuc1 
  ldx #0
  // [49] phi memset::str#4 = (void *)DEFAULT_COLORRAM [phi:main::@10->memset#1] -- pvoz1=pvoc1 
  lda #<DEFAULT_COLORRAM
  sta.z memset.str
  lda #>DEFAULT_COLORRAM
  sta.z memset.str+1
  jsr memset
  // [9] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [10] call memset
  // [49] phi from main::@11 to memset [phi:main::@11->memset]
  // [49] phi memset::c#5 = 0 [phi:main::@11->memset#0] -- vbuxx=vbuc1 
  ldx #0
  // [49] phi memset::str#4 = (void *)VISITS [phi:main::@11->memset#1] -- pvoz1=pvoc1 
  lda #<VISITS
  sta.z memset.str
  lda #>VISITS
  sta.z memset.str+1
  jsr memset
  // main::@12
  // [11] *((char *)TED+OFFSET_STRUCT_MOS7360_TED_BG_COLOR) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta TED+OFFSET_STRUCT_MOS7360_TED_BG_COLOR
  // [12] *((char *)TED+OFFSET_STRUCT_MOS7360_TED_BORDER_COLOR) = 0 -- _deref_pbuc1=vbuc2 
  sta TED+OFFSET_STRUCT_MOS7360_TED_BORDER_COLOR
  // [13] phi from main::@12 to main::@1 [phi:main::@12->main::@1]
  // [13] phi main::x#11 = $14 [phi:main::@12->main::@1#0] -- vbuxx=vbuc1 
  ldx #$14
  // [13] phi main::y#11 = $c [phi:main::@12->main::@1#1] -- vbuz1=vbuc1 
  lda #$c
  sta.z y
  // main::@1
  // main::@2
__b2:
  // [14] main::$24 = (unsigned int)main::y#11 -- vwuz1=_word_vbuz2 
  lda.z y
  sta.z main__24
  lda #0
  sta.z main__24+1
  // [15] main::$29 = main::$24 << 2 -- vwuz1=vwuz2_rol_2 
  lda.z main__24
  asl
  sta.z main__29
  lda.z main__24+1
  rol
  sta.z main__29+1
  asl.z main__29
  rol.z main__29+1
  // [16] main::$30 = main::$29 + main::$24 -- vwuz1=vwuz2_plus_vwuz1 
  clc
  lda.z main__30
  adc.z main__29
  sta.z main__30
  lda.z main__30+1
  adc.z main__29+1
  sta.z main__30+1
  // [17] main::$3 = main::$30 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z main__3
  rol.z main__3+1
  asl.z main__3
  rol.z main__3+1
  asl.z main__3
  rol.z main__3+1
  // [18] main::offset#0 = main::$3 + main::x#11 -- vwuz1=vwuz1_plus_vbuxx 
  txa
  clc
  adc.z offset
  sta.z offset
  bcc !+
  inc.z offset+1
!:
  // [19] main::$6 = VISITS + main::offset#0 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z offset
  clc
  adc #<VISITS
  sta.z main__6
  lda.z offset+1
  adc #>VISITS
  sta.z main__6+1
  // [20] *main::$6 = ++ *main::$6 -- _deref_pbuz1=_inc__deref_pbuz1 
  ldy #0
  lda (main__6),y
  clc
  adc #1
  sta (main__6),y
  // [21] main::cnt#0 = *main::$6 -- vbuyy=_deref_pbuz1 
  lda (main__6),y
  tay
  // [22] main::$8 = DEFAULT_COLORRAM + main::offset#0 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z main__8
  clc
  adc #<DEFAULT_COLORRAM
  sta.z main__8
  lda.z main__8+1
  adc #>DEFAULT_COLORRAM
  sta.z main__8+1
  // [23] main::$9 = main::cnt#0 & $f -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #$f
  // [24] *main::$8 = FADE[main::$9] -- _deref_pbuz1=pbuc1_derefidx_vbuaa 
  tay
  lda FADE,y
  ldy #0
  sta (main__8),y
  // [25] call rand
  jsr rand
  // [26] rand::return#2 = rand::return#0
  // main::@13
  // [27] main::$10 = rand::return#2
  // [28] main::rnd#0 = byte1  main::$10 -- vbuyy=_byte1_vwuz1 
  ldy.z main__10+1
  // [29] main::$12 = main::rnd#0 & $80 -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #$80
  // [30] if(0!=main::$12) goto main::@3 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b3
  // main::@7
  // [31] main::$13 = main::rnd#0 & $40 -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #$40
  // [32] if(0!=main::$13) goto main::@4 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b4
  // main::@8
  // [33] main::y#2 = -- main::y#11 -- vbuz1=_dec_vbuz1 
  dec.z y
  // [34] if(main::y#2!=$ff) goto main::@14 -- vbuz1_neq_vbuc1_then_la1 
  lda #$ff
  cmp.z y
  bne __b6
  // [36] phi from main::@8 to main::@6 [phi:main::@8->main::@6]
  // [36] phi main::x#10 = main::x#11 [phi:main::@8->main::@6#0] -- register_copy 
  // [36] phi main::y#10 = 0 [phi:main::@8->main::@6#1] -- vbuz1=vbuc1 
  lda #0
  sta.z y
  // [35] phi from main::@8 to main::@14 [phi:main::@8->main::@14]
  // main::@14
  // [36] phi from main::@14 main::@15 main::@16 main::@17 main::@6 to main::@6 [phi:main::@14/main::@15/main::@16/main::@17/main::@6->main::@6]
  // [36] phi main::x#10 = main::x#11 [phi:main::@14/main::@15/main::@16/main::@17/main::@6->main::@6#0] -- register_copy 
  // [36] phi main::y#10 = main::y#2 [phi:main::@14/main::@15/main::@16/main::@17/main::@6->main::@6#1] -- register_copy 
  // main::@6
__b6:
  // [37] if(*((char *)TED+OFFSET_STRUCT_MOS7360_TED_RASTER_LO)!=$ff) goto main::@6 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp TED+OFFSET_STRUCT_MOS7360_TED_RASTER_LO
  bne __b6
  // [13] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [13] phi main::x#11 = main::x#10 [phi:main::@6->main::@1#0] -- register_copy 
  // [13] phi main::y#11 = main::y#10 [phi:main::@6->main::@1#1] -- register_copy 
  jmp __b2
  // main::@4
__b4:
  // [38] main::y#1 = ++ main::y#11 -- vbuz1=_inc_vbuz1 
  inc.z y
  // [39] if(main::y#1!=$19) goto main::@16 -- vbuz1_neq_vbuc1_then_la1 
  lda #$19
  cmp.z y
  bne __b6
  // [36] phi from main::@4 to main::@6 [phi:main::@4->main::@6]
  // [36] phi main::x#10 = main::x#11 [phi:main::@4->main::@6#0] -- register_copy 
  // [36] phi main::y#10 = $18 [phi:main::@4->main::@6#1] -- vbuz1=vbuc1 
  lda #$18
  sta.z y
  jmp __b6
  // [40] phi from main::@4 to main::@16 [phi:main::@4->main::@16]
  // main::@16
  // main::@3
__b3:
  // [41] main::$18 = main::rnd#0 & $40 -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #$40
  // [42] if(0!=main::$18) goto main::@5 -- 0_neq_vbuaa_then_la1 
  cmp #0
  bne __b5
  // main::@9
  // [43] main::x#2 = -- main::x#11 -- vbuxx=_dec_vbuxx 
  dex
  // [44] if(main::x#2!=$ff) goto main::@15 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$ff
  bne __b6
  // [36] phi from main::@9 to main::@6 [phi:main::@9->main::@6]
  // [36] phi main::x#10 = 0 [phi:main::@9->main::@6#0] -- vbuxx=vbuc1 
  ldx #0
  // [36] phi main::y#10 = main::y#11 [phi:main::@9->main::@6#1] -- register_copy 
  jmp __b6
  // [45] phi from main::@9 to main::@15 [phi:main::@9->main::@15]
  // main::@15
  // main::@5
__b5:
  // [46] main::x#1 = ++ main::x#11 -- vbuxx=_inc_vbuxx 
  inx
  // [47] if(main::x#1!=$28) goto main::@17 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b6
  // [36] phi from main::@5 to main::@6 [phi:main::@5->main::@6]
  // [36] phi main::x#10 = $27 [phi:main::@5->main::@6#0] -- vbuxx=vbuc1 
  ldx #$27
  // [36] phi main::y#10 = main::y#11 [phi:main::@5->main::@6#1] -- register_copy 
  jmp __b6
  // [48] phi from main::@5 to main::@17 [phi:main::@5->main::@17]
  // main::@17
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] rand_state = 1 -- vwuz1=vwuc1 
  lda #<1
  sta.z rand_state
  lda #>1
  sta.z rand_state+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [5] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  // Colors to fade up/down when visiting a char multiple times
  FADE: .byte 2, $12, $22, $32, $42, $52, $62, $72, $76, $66, $56, $46, $36, $26, $16, 6
.segment Data
  // The number of times each character has been visited
  VISITS: .fill $3e8, 0

