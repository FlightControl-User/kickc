  // Commodore 64 PRG executable file
.file [name="index-pointer-rewrite-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test array index pointer rewriting
// 8bit array with 16bit index
// Fibonacci calculation uses adjacent indices inside the loop
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__4 = 2
  .label main__5 = 4
  .label main__6 = 6
  .label i = 8
    // [0] *fibs = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta fibs
  // [1] *(fibs+1) = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta fibs+1
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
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
  // [5] main::$4 = fibs + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<fibs
  sta.z main__4
  lda.z i+1
  adc #>fibs
  sta.z main__4+1
  // [6] main::$5 = fibs+1 + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<fibs+1
  sta.z main__5
  lda.z i+1
  adc #>fibs+1
  sta.z main__5+1
  // [7] main::$3 = *main::$4 + *main::$5 -- vbuxx=_deref_pbuz1_plus__deref_pbuz2 
  ldy #0
  lda (main__4),y
  clc
  adc (main__5),y
  tax
  // [8] main::$6 = fibs+2 + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<fibs+2
  sta.z main__6
  lda.z i+1
  adc #>fibs+2
  sta.z main__6+1
  // [9] *main::$6 = main::$3 -- _deref_pbuz1=vbuxx 
  txa
  sta (main__6),y
  // [10] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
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
  fibs: .fill $19, 0

