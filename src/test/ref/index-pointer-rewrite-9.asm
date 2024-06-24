  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-9.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// struct array with 16bit index
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_BALL_VEL = 1
  .label OFFSET_STRUCT_BALL_SYM = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__2 = 2
  .label main__8 = 2
  .label i = 4
  .label main__10 = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // main::@1
__b1:
  // [2] if(main::i#2<$19) goto main::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp #$19
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$10 = main::i#2 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z i
  asl
  sta.z main__10
  lda.z i+1
  rol
  sta.z main__10+1
  // [5] main::$2 = main::$10 + main::i#2 -- vwuz1=vwuz1_plus_vwuz2 
  clc
  lda.z main__2
  adc.z i
  sta.z main__2
  lda.z main__2+1
  adc.z i+1
  sta.z main__2+1
  // [6] main::$8 = (char *)balls + main::$2 -- pbuz1=pbuc1_plus_vwuz1 
  lda.z main__8
  clc
  adc #<balls
  sta.z main__8
  lda.z main__8+1
  adc #>balls
  sta.z main__8+1
  // [7] *main::$8 = *main::$8 + main::$8[OFFSET_STRUCT_BALL_VEL] -- _deref_pbuz1=_deref_pbuz1_plus_pbuz1_derefidx_vbuc1 
  ldy #0
  lda (main__8),y
  ldy #OFFSET_STRUCT_BALL_VEL
  clc
  adc (main__8),y
  ldy #0
  sta (main__8),y
  // [8] main::$8[OFFSET_STRUCT_BALL_VEL] = main::$8[OFFSET_STRUCT_BALL_VEL] + $a -- pbuz1_derefidx_vbuc1=pbuz1_derefidx_vbuc1_plus_vbuc2 
  lda #$a
  ldy #OFFSET_STRUCT_BALL_VEL
  clc
  adc (main__8),y
  sta (main__8),y
  // [9] main::$8[OFFSET_STRUCT_BALL_SYM] = '*' -- pbuz1_derefidx_vbuc1=vbuc2 
  lda #'*'
  ldy #OFFSET_STRUCT_BALL_SYM
  sta (main__8),y
  // [10] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  balls: .fill 3*$19, 0

