  // Commodore 64 PRG executable file
.file [name="zpptr.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label zpptr = $1000

    // variables

  .label zpptr2 = 2
  .label w = 4
  .label i = 6
  .label j = 7
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::j#6 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z j
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::j#6 = main::j#1 [phi:main::@5->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::i#4 = 0 [phi:main::@1->main::@2#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::i#4 = main::i#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [3] phi main::k#2 = 0 [phi:main::@2->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // [3] phi from main::@3 to main::@3 [phi:main::@3->main::@3]
  // [3] phi main::k#2 = main::k#1 [phi:main::@3->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [4] main::zpptr2#0 = main::zpptr + main::i#4 -- pbuz1=pbuc1_plus_vbuz2 
  lda.z i
  clc
  adc #<zpptr
  sta.z zpptr2
  lda #>zpptr
  adc #0
  sta.z zpptr2+1
  // [5] main::w#0 = (unsigned int)main::j#6 -- vwuz1=_word_vbuz2 
  lda.z j
  sta.z w
  lda #0
  sta.z w+1
  // [6] main::zpptr2#1 = main::zpptr2#0 + main::w#0 -- pbuz1=pbuz1_plus_vwuz2 
  clc
  lda.z zpptr2
  adc.z w
  sta.z zpptr2
  lda.z zpptr2+1
  adc.z w+1
  sta.z zpptr2+1
  // [7] *main::zpptr2#1 = main::k#2 -- _deref_pbuz1=vbuxx 
  txa
  ldy #0
  sta (zpptr2),y
  // [8] main::k#1 = ++ main::k#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::k#1!=$b) goto main::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b3
  // main::@4
  // [10] main::i#1 = ++ main::i#4 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [11] if(main::i#1!=$b) goto main::@2 -- vbuz1_neq_vbuc1_then_la1 
  lda #$b
  cmp.z i
  bne __b2
  // main::@5
  // [12] main::j#1 = ++ main::j#6 -- vbuz1=_inc_vbuz1 
  inc.z j
  // [13] if(main::j#1!=$b) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  cmp.z j
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

