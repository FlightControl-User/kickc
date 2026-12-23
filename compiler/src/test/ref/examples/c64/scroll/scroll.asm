  // Commodore 64 PRG executable file
.file [name="scroll.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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
  /// The VIC-II MOS 6567/6569
  .label VICII = $d000
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label line = SCREEN+$28

    // variables

  .label nxt = 4
    // [1] call fillscreen
  // [21] phi from main to fillscreen [phi:main->fillscreen]
  jsr fillscreen
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::nxt#10 = TEXT [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // [2] phi main::scroll#7 = 7 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #7
// Wait for raster
  // [2] phi from main::@1 main::@4 to main::@1 [phi:main::@1/main::@4->main::@1]
  // [2] phi main::nxt#10 = main::nxt#10 [phi:main::@1/main::@4->main::@1#0] -- register_copy 
  // [2] phi main::scroll#7 = main::scroll#7 [phi:main::@1/main::@4->main::@1#1] -- register_copy 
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
  // [6] main::scroll#1 = -- main::scroll#7 -- vbuxx=_dec_vbuxx 
  dex
  // [7] if(main::scroll#1!=$ff) goto main::@4 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$ff
  bne __b4
  // [8] phi from main::@3 to main::@5 [phi:main::@3->main::@5]
  // [8] phi main::i#2 = 0 [phi:main::@3->main::@5#0] -- vbuxx=vbuc1 
  ldx #0
// Hard scroll
  // main::@5
__b5:
  // [9] if(main::i#2!=$27) goto main::@6 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$27
  bne __b6
  // main::@7
  // [10] main::c#0 = *main::nxt#10 -- vbuxx=_deref_pbuz1 
  // Render next char
  ldy #0
  lda (nxt),y
  tax
  // [11] if(main::c#0!=0) goto main::@9 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b9
  // main::@8
  // [12] main::c#1 = *TEXT -- vbuxx=_deref_pbuc1 
  ldx TEXT
  // [13] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // [13] phi main::nxt#4 = TEXT [phi:main::@8->main::@9#0] -- pbuz1=pbuc1 
  lda #<TEXT
  sta.z nxt
  lda #>TEXT
  sta.z nxt+1
  // [13] phi main::c#2 = main::c#1 [phi:main::@8->main::@9#1] -- register_copy 
  // [13] phi from main::@7 to main::@9 [phi:main::@7->main::@9]
  // [13] phi main::nxt#4 = main::nxt#10 [phi:main::@7->main::@9#0] -- register_copy 
  // [13] phi main::c#2 = main::c#0 [phi:main::@7->main::@9#1] -- register_copy 
  // main::@9
__b9:
  // [14] *(main::line+$27) = main::c#2 -- _deref_pbuc1=vbuxx 
  stx line+$27
  // [15] main::nxt#1 = ++ main::nxt#4 -- pbuz1=_inc_pbuz1 
  inc.z nxt
  bne !+
  inc.z nxt+1
!:
  // [16] phi from main::@9 to main::@4 [phi:main::@9->main::@4]
  // [16] phi main::nxt#11 = main::nxt#1 [phi:main::@9->main::@4#0] -- register_copy 
  // [16] phi main::scroll#4 = 7 [phi:main::@9->main::@4#1] -- vbuxx=vbuc1 
  ldx #7
  // [16] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // [16] phi main::nxt#11 = main::nxt#10 [phi:main::@3->main::@4#0] -- register_copy 
  // [16] phi main::scroll#4 = main::scroll#1 [phi:main::@3->main::@4#1] -- register_copy 
  // main::@4
__b4:
  // [17] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2) = main::scroll#4 -- _deref_pbuc1=vbuxx 
  stx VICII+OFFSET_STRUCT_MOS6569_VICII_CONTROL2
  // [18] *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) = -- *((char *)VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec VICII+OFFSET_STRUCT_MOS6569_VICII_BG_COLOR
  jmp __b1
  // main::@6
__b6:
  // [19] main::line[main::i#2] = (main::line+1)[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda line+1,x
  sta line,x
  // [20] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] phi from main::@6 to main::@5 [phi:main::@6->main::@5]
  // [8] phi main::i#2 = main::i#1 [phi:main::@6->main::@5#0] -- register_copy 
  jmp __b5
}

    // code segment
.segment Code
  // fillscreen
// void fillscreen(char *screen, char fill)
fillscreen: {

    // constants
  .const fill = $20

    // variables

  .label cursor = 2
    // [22] phi from fillscreen to fillscreen::@1 [phi:fillscreen->fillscreen::@1]
  // [22] phi fillscreen::cursor#2 = SCREEN [phi:fillscreen->fillscreen::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z cursor
  lda #>SCREEN
  sta.z cursor+1
  // fillscreen::@1
__b1:
  // [23] if(fillscreen::cursor#2<SCREEN+$3e8) goto fillscreen::@2 -- pbuz1_lt_pbuc1_then_la1 
  lda.z cursor+1
  cmp #>SCREEN+$3e8
  bcc __b2
  bne !+
  lda.z cursor
  cmp #<SCREEN+$3e8
  bcc __b2
!:
  // fillscreen::@return
  // [24] return 
  rts
  // fillscreen::@2
__b2:
  // [25] *fillscreen::cursor#2 = fillscreen::fill#0 -- _deref_pbuz1=vbuc1 
  lda #fill
  ldy #0
  sta (cursor),y
  // [26] fillscreen::cursor#1 = ++ fillscreen::cursor#2 -- pbuz1=_inc_pbuz1 
  inc.z cursor
  bne !+
  inc.z cursor+1
!:
  // [22] phi from fillscreen::@2 to fillscreen::@1 [phi:fillscreen::@2->fillscreen::@1]
  // [22] phi fillscreen::cursor#2 = fillscreen::cursor#1 [phi:fillscreen::@2->fillscreen::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  TEXT: .text "-= this is rex of camelot testing a scroller created in kickc. kickc is an optimizing c-compiler for 6502 assembler. =-     "
  .byte 0

