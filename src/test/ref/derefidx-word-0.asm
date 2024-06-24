  // Commodore 64 PRG executable file
.file [name="derefidx-word-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that array-indexing by a word variable is turned into pointer addition
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label main__1 = 2
  .label i = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z i
  sta.z i+1
  // main::@1
__b1:
  // [2] if(main::i#2<$3e8) goto main::@2 -- vwuz1_lt_vwuc1_then_la1 
  lda.z i+1
  cmp #>$3e8
  bcc __b2
  bne !+
  lda.z i
  cmp #<$3e8
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::screen + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<screen
  sta.z main__1
  lda.z i+1
  adc #>screen
  sta.z main__1+1
  // [5] *main::$1 = 'a' -- _deref_pbuz1=vbuc1 
  lda #'a'
  ldy #0
  sta (main__1),y
  // [6] main::i#1 = main::i#2 + $28 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z i
  sta.z i
  bcc !+
  inc.z i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

