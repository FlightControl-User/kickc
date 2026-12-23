  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// 16bit array with 16bit index
// Fibonacci calculation uses adjacent indices inside the loop
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 2
  .label main__1 = 4
  .label main__10 = 6
  .label main__11 = 4
  .label main__2 = 6
  .label main__3 = 6
  .label main__6 = 8
  .label main__7 = 6
  .label main__8 = 4
  .label main__9 = 8
    // [0] *fibs = 0 -- _deref_pwuc1=vbuc2 
  lda #<0
  sta fibs
  sta fibs+1
  // [1] *(fibs+1*SIZEOF_UNSIGNED_INT) = 1 -- _deref_pwuc1=vbuc2 
  lda #<1
  sta fibs+1*SIZEOF_UNSIGNED_INT
  lda #>1
  sta fibs+1*SIZEOF_UNSIGNED_INT+1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  sta.z i
  sta.z i+1
  // main::@1
__b1:
  // [3] if(main::i#2<$19-2) goto main::@2 -- vwuz1_lt_vbuc1_then_la1 
  lda.z i+1
  bne !+
  lda.z i
  cmp #$19-2
  bcc __b2
!:
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] main::$1 = main::i#2 + 2 -- vwuz1=vwuz2_plus_vbuc1 
  lda #2
  clc
  adc.z i
  sta.z main__1
  lda #0
  adc.z i+1
  sta.z main__1+1
  // [6] main::$2 = main::i#2 + 1 -- vwuz1=vwuz2_plus_1 
  clc
  lda.z i
  adc #1
  sta.z main__2
  lda.z i+1
  adc #0
  sta.z main__2+1
  // [7] main::$6 = main::i#2 << 1 -- vwuz1=vwuz2_rol_1 
  lda.z i
  asl
  sta.z main__6
  lda.z i+1
  rol
  sta.z main__6+1
  // [8] main::$7 = main::$2 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z main__7
  rol.z main__7+1
  // [9] main::$9 = fibs + main::$6 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z main__9
  clc
  adc #<fibs
  sta.z main__9
  lda.z main__9+1
  adc #>fibs
  sta.z main__9+1
  // [10] main::$10 = fibs + main::$7 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z main__10
  clc
  adc #<fibs
  sta.z main__10
  lda.z main__10+1
  adc #>fibs
  sta.z main__10+1
  // [11] main::$3 = *main::$9 + *main::$10 -- vwuz1=_deref_pwuz2_plus__deref_pwuz1 
  ldy #0
  clc
  lda (main__3),y
  adc (main__9),y
  pha
  iny
  lda (main__3),y
  adc (main__9),y
  sta.z main__3+1
  pla
  sta.z main__3
  // [12] main::$8 = main::$1 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z main__8
  rol.z main__8+1
  // [13] main::$11 = fibs + main::$8 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z main__11
  clc
  adc #<fibs
  sta.z main__11
  lda.z main__11+1
  adc #>fibs
  sta.z main__11+1
  // [14] *main::$11 = main::$3 -- _deref_pwuz1=vwuz2 
  ldy #0
  lda.z main__3
  sta (main__11),y
  iny
  lda.z main__3+1
  sta (main__11),y
  // [15] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [2] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  fibs: .fill 2*$19, 0

