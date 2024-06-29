  // Commodore 64 PRG executable file
.file [name="pointer-plus-signed-word.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test adding a signed word to a pointer
// Fragment pbuz1=pbuc1_plus_vwsz1.asm supplied by Richard-William Loerakker
  // Global constants and variables

    // constants
  .label SCREEN = $400+$28*$a

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 2
  .label sc = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = -$a [phi:main->main::@1#0] -- vwsz1=vwsc1 
  lda #<-$a
  sta.z i
  lda #>-$a
  sta.z i+1
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::sc#0 = SCREEN + main::i#2 -- pbuz1=pbuc1_plus_vwsz2 
  lda #<SCREEN
  clc
  adc.z i
  sta.z sc
  lda #>SCREEN
  adc.z i+1
  sta.z sc+1
  // [3] *main::sc#0 = (char)main::i#2 -- _deref_pbuz1=_byte_vwsz2 
  lda.z i
  ldy #0
  sta (sc),y
  // [4] main::i#1 = ++ main::i#2 -- vwsz1=_inc_vwsz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [5] if(main::i#1!=$b) goto main::@1 -- vwsz1_neq_vwuc1_then_la1 
  lda.z i+1
  cmp #>$b
  bne __b1
  lda.z i
  cmp #<$b
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

