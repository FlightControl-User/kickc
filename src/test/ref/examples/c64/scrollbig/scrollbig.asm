  // Commodore 64 PRG executable file
.file [name="scrollbig.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// An 8x8 char letter scroller
/// @file
/// Commodore 64 Registers and Constants
/// @file
/// The MOS 6526 Complex Interface Adapter (CIA)
///
/// http://archive.6502.org/datasheets/mos_6526_cia_recreated.pdf
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_MOS6569_VICII_RASTER = $12
  .label OFFSET_STRUCT_MOS6569_VICII_BG_COLOR = $21
  .label OFFSET_STRUCT_MOS6569_VICII_CONTROL2 = $16
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The address of the CHARGEN character set
  .label CHARGEN = $d000
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  .label SCREEN = $400

    // variables

  .label current_chargen = 2
  .label nxt = 4
  .label current_bit = 6
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call fillscreen
  // [8] phi from main to fillscreen [phi:main->fillscreen]
  jsr fillscreen
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi current_chargen#28 = CHARGEN [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<CHARGEN
  sta.z current_chargen
  lda #>CHARGEN
  sta.z current_chargen+1
  // [2] phi nxt#33 = TEXT [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // [2] phi current_bit#30 = 1 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  lda #1
  sta.z current_bit
  // [2] phi scroll#19 = 7 [phi:main->main::@1#3] -- vbuxx=vbuc1 
  ldx #7
// Wait for raster
  // [2] phi from main::@1 main::@4 to main::@1 [phi:main::@1/main::@4->main::@1]
  // [2] phi current_chargen#28 = current_chargen#28 [phi:main::@1/main::@4->main::@1#0] -- register_copy 
  // [2] phi nxt#33 = nxt#33 [phi:main::@1/main::@4->main::@1#1] -- register_copy 
  // [2] phi current_bit#30 = current_bit#30 [phi:main::@1/main::@4->main::@1#2] -- register_copy 
  // [2] phi scroll#19 = scroll#19 [phi:main::@1/main::@4->main::@1#3] -- register_copy 
  // main::@1
__b1:
  // [3] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)!=$fe) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$fe
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  bne __b1
  // main::@2
__b2:
  // [4] if(*((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER)!=$ff) goto main::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp VICII+OFFSET_STRUCT_MOS6569_VICII_RASTER
  bne __b2
  // main::@3
  // [5] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) = ++ *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR
  // [6] call scroll_soft
  jsr scroll_soft
  // main::@4
  // [7] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) = -- *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR
  jmp __b1
}

    // code segment
.segment Code
  // scroll_soft
// void scroll_soft()
scroll_soft: {

    // constants

    // variables

    // [14] scroll#2 = -- scroll#19 -- vbuxx=_dec_vbuxx 
  dex
  // [15] if(scroll#2!=$ff) goto scroll_soft::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$ff
  bne __b1
  // [16] phi from scroll_soft to scroll_soft::@2 [phi:scroll_soft->scroll_soft::@2]
  // scroll_soft::@2
  // [17] call scroll_bit
  jsr scroll_bit
  // [18] phi from scroll_soft::@2 to scroll_soft::@1 [phi:scroll_soft::@2->scroll_soft::@1]
  // [18] phi current_chargen#12 = current_chargen#21 [phi:scroll_soft::@2->scroll_soft::@1#0] -- register_copy 
  // [18] phi nxt#15 = nxt#37 [phi:scroll_soft::@2->scroll_soft::@1#1] -- register_copy 
  // [18] phi current_bit#13 = current_bit#23 [phi:scroll_soft::@2->scroll_soft::@1#2] -- register_copy 
  // [18] phi scroll#11 = 7 [phi:scroll_soft::@2->scroll_soft::@1#3] -- vbuxx=vbuc1 
  ldx #7
  // [18] phi from scroll_soft to scroll_soft::@1 [phi:scroll_soft->scroll_soft::@1]
  // [18] phi current_chargen#12 = current_chargen#28 [phi:scroll_soft->scroll_soft::@1#0] -- register_copy 
  // [18] phi nxt#15 = nxt#33 [phi:scroll_soft->scroll_soft::@1#1] -- register_copy 
  // [18] phi current_bit#13 = current_bit#30 [phi:scroll_soft->scroll_soft::@1#2] -- register_copy 
  // [18] phi scroll#11 = scroll#2 [phi:scroll_soft->scroll_soft::@1#3] -- register_copy 
  // scroll_soft::@1
__b1:
  // [19] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2) = scroll#11 -- _deref_pbuc1=vbuxx 
  stx VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2
  // scroll_soft::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // scroll_bit
// void scroll_bit()
scroll_bit: {

    // constants

    // variables

  .label sc = 7
  .label c = 9
  .label scroll_bit__7 = 9
    // [21] current_bit#4 = current_bit#30 >> 1 -- vbuz1=vbuz1_ror_1 
  lsr.z current_bit
  // [22] if(current_bit#4!=0) goto scroll_bit::@1 -- vbuz1_neq_0_then_la1 
  lda.z current_bit
  bne __b1
  // [23] phi from scroll_bit to scroll_bit::@2 [phi:scroll_bit->scroll_bit::@2]
  // scroll_bit::@2
  // [24] call next_char
  jsr next_char
  // [25] next_char::return#0 = next_char::return#1 -- vbuaa=vbuxx 
  txa
  // scroll_bit::@8
  // [26] scroll_bit::c#0 = next_char::return#0 -- vwuz1=vbuaa 
  sta.z c
  lda #0
  sta.z c+1
  // [27] scroll_bit::$7 = scroll_bit::c#0 << 3 -- vwuz1=vwuz1_rol_3 
  asl.z scroll_bit__7
  rol.z scroll_bit__7+1
  asl.z scroll_bit__7
  rol.z scroll_bit__7+1
  asl.z scroll_bit__7
  rol.z scroll_bit__7+1
  // [28] current_chargen#4 = CHARGEN + scroll_bit::$7 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z current_chargen
  clc
  adc #<CHARGEN
  sta.z current_chargen
  lda.z current_chargen+1
  adc #>CHARGEN
  sta.z current_chargen+1
  // [29] phi from scroll_bit::@8 to scroll_bit::@1 [phi:scroll_bit::@8->scroll_bit::@1]
  // [29] phi nxt#37 = nxt#20 [phi:scroll_bit::@8->scroll_bit::@1#0] -- register_copy 
  // [29] phi current_bit#23 = $80 [phi:scroll_bit::@8->scroll_bit::@1#1] -- vbuz1=vbuc1 
  lda #$80
  sta.z current_bit
  // [29] phi current_chargen#21 = current_chargen#4 [phi:scroll_bit::@8->scroll_bit::@1#2] -- register_copy 
  // [29] phi from scroll_bit to scroll_bit::@1 [phi:scroll_bit->scroll_bit::@1]
  // [29] phi nxt#37 = nxt#33 [phi:scroll_bit->scroll_bit::@1#0] -- register_copy 
  // [29] phi current_bit#23 = current_bit#4 [phi:scroll_bit->scroll_bit::@1#1] -- register_copy 
  // [29] phi current_chargen#21 = current_chargen#28 [phi:scroll_bit->scroll_bit::@1#2] -- register_copy 
  // scroll_bit::@1
__b1:
  // [30] call scroll_hard
  // [52] phi from scroll_bit::@1 to scroll_hard [phi:scroll_bit::@1->scroll_hard]
  jsr scroll_hard
  // scroll_bit::@7
  // asm { sei  }
  sei
  // [32] *PROCPORT = $32 -- _deref_pbuc1=vbuc2 
  lda #$32
  sta.z PROCPORT
  // [33] phi from scroll_bit::@7 to scroll_bit::@3 [phi:scroll_bit::@7->scroll_bit::@3]
  // [33] phi scroll_bit::sc#2 = SCREEN+$28+$27 [phi:scroll_bit::@7->scroll_bit::@3#0] -- pbuz1=pbuc1 
  lda #<SCREEN+$28+$27
  sta.z sc
  lda #>SCREEN+$28+$27
  sta.z sc+1
  // [33] phi scroll_bit::r#2 = 0 [phi:scroll_bit::@7->scroll_bit::@3#1] -- vbuxx=vbuc1 
  ldx #0
  // [33] phi from scroll_bit::@4 to scroll_bit::@3 [phi:scroll_bit::@4->scroll_bit::@3]
  // [33] phi scroll_bit::sc#2 = scroll_bit::sc#1 [phi:scroll_bit::@4->scroll_bit::@3#0] -- register_copy 
  // [33] phi scroll_bit::r#2 = scroll_bit::r#1 [phi:scroll_bit::@4->scroll_bit::@3#1] -- register_copy 
  // scroll_bit::@3
__b3:
  // [34] scroll_bit::bits#0 = current_chargen#21[scroll_bit::r#2] -- vbuaa=pbuz1_derefidx_vbuxx 
  txa
  tay
  lda (current_chargen),y
  // [35] scroll_bit::$9 = scroll_bit::bits#0 & current_bit#23 -- vbuaa=vbuaa_band_vbuz1 
  and.z current_bit
  // [36] if(scroll_bit::$9==0) goto scroll_bit::@4 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b2
  // [37] phi from scroll_bit::@3 to scroll_bit::@5 [phi:scroll_bit::@3->scroll_bit::@5]
  // scroll_bit::@5
  // [38] phi from scroll_bit::@5 to scroll_bit::@4 [phi:scroll_bit::@5->scroll_bit::@4]
  // [38] phi scroll_bit::b#2 = $80+' ' [phi:scroll_bit::@5->scroll_bit::@4#0] -- vbuaa=vbuc1 
  lda #$80+' '
  jmp __b4
  // [38] phi from scroll_bit::@3 to scroll_bit::@4 [phi:scroll_bit::@3->scroll_bit::@4]
__b2:
  // [38] phi scroll_bit::b#2 = ' ' [phi:scroll_bit::@3->scroll_bit::@4#0] -- vbuaa=vbuc1 
  lda #' '
  // scroll_bit::@4
__b4:
  // [39] *scroll_bit::sc#2 = scroll_bit::b#2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (sc),y
  // [40] scroll_bit::sc#1 = scroll_bit::sc#2 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z sc
  sta.z sc
  bcc !+
  inc.z sc+1
!:
  // [41] scroll_bit::r#1 = ++ scroll_bit::r#2 -- vbuxx=_inc_vbuxx 
  inx
  // [42] if(scroll_bit::r#1!=8) goto scroll_bit::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b3
  // scroll_bit::@6
  // [43] *PROCPORT = $37 -- _deref_pbuc1=vbuc2 
  lda #$37
  sta.z PROCPORT
  // asm { cli  }
  cli
  // scroll_bit::@return
  // [45] return 
  rts
}

    // code segment
.segment Code
  // next_char
// Find the next char of the scroll text
// __register(X) char next_char()
next_char: {

    // constants

    // variables

    // [46] next_char::c#0 = *nxt#33 -- vbuxx=_deref_pbuz1 
  ldy #0
  lda (nxt),y
  tax
  // [47] if(next_char::c#0!=0) goto next_char::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // next_char::@2
  // [48] next_char::c#1 = *TEXT -- vbuxx=_deref_pbuc1 
  ldx TEXT
  // [49] phi from next_char::@2 to next_char::@1 [phi:next_char::@2->next_char::@1]
  // [49] phi next_char::return#1 = next_char::c#1 [phi:next_char::@2->next_char::@1#0] -- register_copy 
  // [49] phi nxt#19 = TEXT [phi:next_char::@2->next_char::@1#1] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // [49] phi from next_char to next_char::@1 [phi:next_char->next_char::@1]
  // [49] phi next_char::return#1 = next_char::c#0 [phi:next_char->next_char::@1#0] -- register_copy 
  // [49] phi nxt#19 = nxt#33 [phi:next_char->next_char::@1#1] -- register_copy 
  // next_char::@1
__b1:
  // [50] nxt#20 = ++ nxt#19 -- pbuz1=_inc_pbuz1 
  inc.z nxt
  bne !+
  inc.z nxt+1
!:
  // next_char::@return
  // [51] return 
  rts
}

    // code segment
.segment Code
  // scroll_hard
// void scroll_hard()
scroll_hard: {

    // constants

    // variables

    // [53] phi from scroll_hard to scroll_hard::@1 [phi:scroll_hard->scroll_hard::@1]
  // [53] phi scroll_hard::i#2 = 0 [phi:scroll_hard->scroll_hard::@1#0] -- vbuxx=vbuc1 
  ldx #0
// Hard scroll
  // scroll_hard::@1
__b1:
  // [54] if(scroll_hard::i#2!=$27) goto scroll_hard::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$27
  bne __b2
  // scroll_hard::@return
  // [55] return 
  rts
  // scroll_hard::@2
__b2:
  // [56] SCREEN[scroll_hard::i#2] = (SCREEN+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+1,x
  sta SCREEN,x
  // [57] (SCREEN+$28*1)[scroll_hard::i#2] = (SCREEN+$28*1+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28*1+1,x
  sta SCREEN+$28*1,x
  // [58] (SCREEN+$28*2)[scroll_hard::i#2] = (SCREEN+$28*2+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28*2+1,x
  sta SCREEN+$28*2,x
  // [59] (SCREEN+$28*3)[scroll_hard::i#2] = (SCREEN+$28*3+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28*3+1,x
  sta SCREEN+$28*3,x
  // [60] (SCREEN+$28*4)[scroll_hard::i#2] = (SCREEN+$28*4+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28*4+1,x
  sta SCREEN+$28*4,x
  // [61] (SCREEN+$28*5)[scroll_hard::i#2] = (SCREEN+$28*5+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28*5+1,x
  sta SCREEN+$28*5,x
  // [62] (SCREEN+$28*6)[scroll_hard::i#2] = (SCREEN+$28*6+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28*6+1,x
  sta SCREEN+$28*6,x
  // [63] (SCREEN+(unsigned int)$28*7)[scroll_hard::i#2] = (SCREEN+(unsigned int)$28*7+1)[scroll_hard::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda SCREEN+$28*7+1,x
  sta SCREEN+$28*7,x
  // [64] scroll_hard::i#1 = ++ scroll_hard::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [53] phi from scroll_hard::@2 to scroll_hard::@1 [phi:scroll_hard::@2->scroll_hard::@1]
  // [53] phi scroll_hard::i#2 = scroll_hard::i#1 [phi:scroll_hard::@2->scroll_hard::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // fillscreen
// Fill the screen with one char
// void fillscreen(char *screen, char fill)
fillscreen: {

    // constants
  .const fill = $20

    // variables

  .label cursor = 9
    // [9] phi from fillscreen to fillscreen::@1 [phi:fillscreen->fillscreen::@1]
  // [9] phi fillscreen::cursor#2 = SCREEN [phi:fillscreen->fillscreen::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z cursor
  lda #>SCREEN
  sta.z cursor+1
  // fillscreen::@1
__b1:
  // [10] if(fillscreen::cursor#2<SCREEN+$3e8) goto fillscreen::@2 -- pbuz1_lt_pbuc1_then_la1 
  lda.z cursor+1
  cmp #>SCREEN+$3e8
  bcc __b2
  bne !+
  lda.z cursor
  cmp #<SCREEN+$3e8
  bcc __b2
!:
  // fillscreen::@return
  // [11] return 
  rts
  // fillscreen::@2
__b2:
  // [12] *fillscreen::cursor#2 = fillscreen::fill#0 -- _deref_pbuz1=vbuc1 
  lda #fill
  ldy #0
  sta (cursor),y
  // [13] fillscreen::cursor#1 = ++ fillscreen::cursor#2 -- pbuz1=_inc_pbuz1 
  inc.z cursor
  bne !+
  inc.z cursor+1
!:
  // [9] phi from fillscreen::@2 to fillscreen::@1 [phi:fillscreen::@2->fillscreen::@1]
  // [9] phi fillscreen::cursor#2 = fillscreen::cursor#1 [phi:fillscreen::@2->fillscreen::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  TEXT: .text "-= this is rex of camelot testing a scroller created in kickc. kickc is an optimizing c-compiler for 6502 assembler. =-     "
  .byte 0

