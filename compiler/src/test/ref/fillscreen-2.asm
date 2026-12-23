  // Commodore 64 PRG executable file
.file [name="fillscreen-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Fill screen using an word-based index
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

  .label i = 2
  .label main__1 = 4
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
  // [4] main::$1 = SCREEN + main::i#2 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z i
  clc
  adc #<SCREEN
  sta.z main__1
  lda.z i+1
  adc #>SCREEN
  sta.z main__1+1
  // [5] *main::$1 = ' ' -- _deref_pbuz1=vbuc1 
  lda #' '
  ldy #0
  sta (main__1),y
  // [6] main::i#1 = ++ main::i#2 -- vwuz1=_inc_vwuz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

