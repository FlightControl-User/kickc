  // Commodore 64 PRG executable file
.file [name="word-pointer-iteration.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple word pointer iteration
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

  .label idx = 2
  .label w = 3
  .label wp = 5
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::idx#4 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  txa
  sta.z idx
  // [1] phi main::wp#2 = main::words [phi:main->main::@1#2] -- pwuz1=pwuc1 
  lda #<words
  sta.z wp
  lda #>words
  sta.z wp+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::idx#4 = main::idx#3 [phi:main::@1->main::@1#1] -- register_copy 
  // [1] phi main::wp#2 = main::wp#1 [phi:main::@1->main::@1#2] -- register_copy 
  // main::@1
__b1:
  // [2] main::w#0 = *main::wp#2 -- vwuz1=_deref_pwuz2 
  ldy #0
  lda (wp),y
  sta.z w
  iny
  lda (wp),y
  sta.z w+1
  // [3] main::wp#1 = main::wp#2 + SIZEOF_UNSIGNED_INT -- pwuz1=pwuz1_plus_vbuc1 
  lda #SIZEOF_UNSIGNED_INT
  clc
  adc.z wp
  sta.z wp
  bcc !+
  inc.z wp+1
!:
  // [4] main::$0 = byte0  main::w#0 -- vbuaa=_byte0_vwuz1 
  lda.z w
  // [5] main::SCREEN[main::idx#4] = main::$0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z idx
  sta SCREEN,y
  // [6] main::idx#1 = ++ main::idx#4 -- vbuyy=_inc_vbuz1 
  iny
  // [7] main::$1 = byte1  main::w#0 -- vbuaa=_byte1_vwuz1 
  lda.z w+1
  // [8] main::SCREEN[main::idx#1] = main::$1 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta SCREEN,y
  // [9] main::idx#2 = ++ main::idx#1 -- vbuaa=_inc_vbuyy 
  iny
  tya
  // [10] main::idx#3 = ++ main::idx#2 -- vbuz1=_inc_vbuaa 
  clc
  adc #1
  sta.z idx
  // [11] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [12] if(main::i#1!=4) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // main::@return
  // [13] return 
  rts
.segment Data
  // Clever word array that represents C64 numbers 0-7
  words: .word $3130, $3332, $3534, $3736
}

    // File Data Internal or Ignore

