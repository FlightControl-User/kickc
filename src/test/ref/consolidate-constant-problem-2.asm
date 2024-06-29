  // Commodore 64 PRG executable file
.file [name="consolidate-constant-problem-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Constant consolidation produces a byte* + byte* error
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__2 = 2
  .label sc = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::COLS#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::COLS#2<2) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #2
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::COLS#2 << 2 -- vbuaa=vbuxx_rol_2 
  txa
  asl
  asl
  // [5] main::$2 = SCREEN + main::$1 -- pbuz1=pbuc1_plus_vbuaa 
  clc
  adc #<SCREEN
  sta.z main__2
  lda #>SCREEN
  adc #0
  sta.z main__2+1
  // [6] main::sc#0 = main::$2 + 2 -- pbuz1=pbuz1_plus_vbuc1 
  lda #2
  clc
  adc.z sc
  sta.z sc
  bcc !+
  inc.z sc+1
!:
  // [7] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [7] phi main::i#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@3
__b3:
  // [8] if(main::i#2<4) goto main::@4 -- vbuyy_lt_vbuc1_then_la1 
  cpy #4
  bcc __b4
  // main::@5
  // [9] main::COLS#1 = ++ main::COLS#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::COLS#2 = main::COLS#1 [phi:main::@5->main::@1#0] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [10] main::sc#0[main::i#2] = main::COLS#2 -- pbuz1_derefidx_vbuyy=vbuxx 
  txa
  sta (sc),y
  // [11] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [7] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [7] phi main::i#2 = main::i#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
}

    // File Data Internal or Ignore

