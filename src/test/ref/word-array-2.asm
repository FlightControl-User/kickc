  // Commodore 64 PRG executable file
.file [name="word-array-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a word-array with 128+ elements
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
  .label SCREEN = $400

    // variables

  .label main__1 = 2
  .label main__3 = 4
  .label main__6 = 2
  .label main__7 = 4
  .label main__8 = 4
  .label main__0 = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$6 = (unsigned int)main::i#2 -- vwuz1=_word_vbuxx 
  txa
  sta.z main__6
  lda #0
  sta.z main__6+1
  // [3] main::$0 = main::$6 << 8 -- vwuz1=vwuz1_rol_8 
  lda.z main__0
  sta.z main__0+1
  lda #0
  sta.z main__0
  // [4] main::$1 = main::$0 + main::i#2 -- vwuz1=vwuz1_plus_vbuxx 
  txa
  clc
  adc.z main__1
  sta.z main__1
  bcc !+
  inc.z main__1+1
!:
  // [5] main::$7 = (unsigned int)main::i#2 -- vwuz1=_word_vbuxx 
  txa
  sta.z main__7
  lda #0
  sta.z main__7+1
  // [6] main::$3 = main::$7 << 1 -- vwuz1=vwuz1_rol_1 
  asl.z main__3
  rol.z main__3+1
  // [7] main::$8 = words + main::$3 -- pwuz1=pwuc1_plus_vwuz1 
  lda.z main__8
  clc
  adc #<words
  sta.z main__8
  lda.z main__8+1
  adc #>words
  sta.z main__8+1
  // [8] *main::$8 = main::$1 -- _deref_pwuz1=vwuz2 
  ldy #0
  lda.z main__1
  sta (main__8),y
  iny
  lda.z main__1+1
  sta (main__8),y
  // [9] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] if(main::i#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // main::@2
  // [11] *main::SCREEN = *(words+$ff*SIZEOF_UNSIGNED_INT) -- _deref_pwuc1=_deref_pwuc2 
  lda words+$ff*SIZEOF_UNSIGNED_INT
  sta SCREEN
  lda words+$ff*SIZEOF_UNSIGNED_INT+1
  sta SCREEN+1
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  words: .fill 2*$100, 0

