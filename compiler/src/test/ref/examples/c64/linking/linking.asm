  .file [name="linking.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data, CodeHigh, DataHigh"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$0810]
.segmentdef Data [startAfter="Code"]
.segmentdef CodeHigh [start=$4000]
.segmentdef DataHigh [startAfter="CodeHigh"]
.segment Basic
:BasicUpstart(main)
.segment Code


    // File Comments
// Example showing how to perform linking using a linker-file
// The linker file is created using KickAssembler segments.
// See the KickAssembler manual for description of the format http://theweb.dk/KickAssembler/
// Specifying the linker script file is done using the #pragma link(<file>)
// It can also be specified using kickc command line option -T <file>
  // Global constants and variables

    // constants
  .label BG_COLOR = $d021
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] base[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta base,x
  // [3] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::i#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // main::@2
__b2:
  // [5] fillscreen::c#0 = *BG_COLOR -- vbuz1=_deref_pbuc1 
  lda BG_COLOR
  sta.z fillscreen.c
  // [6] call fillscreen
  // [8] phi from main::@2 to fillscreen [phi:main::@2->fillscreen]
  jsr fillscreen
  // main::@3
  // [7] *BG_COLOR = ++ *BG_COLOR -- _deref_pbuc1=_inc__deref_pbuc1 
  inc BG_COLOR
  jmp __b2
}

    // code segment
.segment CodeHigh
  // fillscreen
// void fillscreen(__zp(4) char c)
fillscreen: {

    // constants

    // variables

  .label c = 2
  .label screen = 3
    // [9] phi from fillscreen to fillscreen::@1 [phi:fillscreen->fillscreen::@1]
  // [9] phi fillscreen::i#2 = 0 [phi:fillscreen->fillscreen::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [9] phi fillscreen::screen#2 = SCREEN [phi:fillscreen->fillscreen::@1#1] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z screen
  lda #>SCREEN
  sta.z screen+1
  // fillscreen::@1
__b1:
  // [10] if(fillscreen::screen#2<SCREEN+$3e8) goto fillscreen::@2 -- pbuz1_lt_pbuc1_then_la1 
  lda.z screen+1
  cmp #>SCREEN+$3e8
  bcc __b2
  bne !+
  lda.z screen
  cmp #<SCREEN+$3e8
  bcc __b2
!:
  // fillscreen::@return
  // [11] return 
  rts
  // fillscreen::@2
__b2:
  // [12] fillscreen::$2 = fillscreen::c#0 + base[fillscreen::i#2] -- vbuaa=vbuz1_plus_pbuc1_derefidx_vbuxx 
  lda base,x
  clc
  adc.z c
  // [13] *fillscreen::screen#2 = fillscreen::$2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [14] fillscreen::i#1 = ++ fillscreen::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [15] fillscreen::screen#1 = ++ fillscreen::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [9] phi from fillscreen::@2 to fillscreen::@1 [phi:fillscreen::@2->fillscreen::@1]
  // [9] phi fillscreen::i#2 = fillscreen::i#1 [phi:fillscreen::@2->fillscreen::@1#0] -- register_copy 
  // [9] phi fillscreen::screen#2 = fillscreen::screen#1 [phi:fillscreen::@2->fillscreen::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment DataHigh
  base: .fill $100, 0

