  // Commodore 64 PRG executable file
.file [name="static-register-optimization-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// https://gitlab.com/camelot/kickc/issues/336
// ASM Static Register Value analysis erronously believes >-1 == 0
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
  .label lasti = 6
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::lasti#2 = -1 [phi:main->main::@1#0] -- vwsz1=vwsc1 
  lda #<-1
  sta.z lasti
  sta.z lasti+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vwsz1=vwsc1 
  lda #<0
  sta.z i
  sta.z i+1
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vwsz1_lt_vwuc1_then_la1 
  lda.z i+1
  bmi __b2
  cmp #>$a
  bcc __b2
  bne !+
  lda.z i
  cmp #<$a
  bcc __b2
!:
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::screen + main::i#2 -- pbuz1=pbuc1_plus_vwsz2 
  lda #<screen
  clc
  adc.z i
  sta.z main__1
  lda #>screen
  adc.z i+1
  sta.z main__1+1
  // [5] *main::$1 = (char)main::lasti#2 -- _deref_pbuz1=_byte_vwsz2 
  lda.z lasti
  ldy #0
  sta (main__1),y
  // [6] main::lasti#1 = main::i#2 -- vwsz1=vwsz2 
  lda.z i
  sta.z lasti
  lda.z i+1
  sta.z lasti+1
  // [7] main::i#1 = ++ main::i#2 -- vwsz1=_inc_vwsz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::lasti#2 = main::lasti#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

