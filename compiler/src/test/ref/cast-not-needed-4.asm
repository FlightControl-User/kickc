  // Commodore 64 PRG executable file
.file [name="cast-not-needed-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a cast that is not needed
// When assigning a char from an integer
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

  .label i = 2
  .label screen = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::screen#2 = (char *) 1024 [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi main::i#2 = -$3e8 [phi:main->main::@1#1] -- vwsz1=vwsc1 
  lda #<-$3e8
  sta.z i
  lda #>-$3e8
  sta.z i+1
  // main::@1
__b1:
  // [2] if(main::i#2<$3e8) goto main::@2 -- vwsz1_lt_vwsc1_then_la1 
  lda.z i
  cmp #<$3e8
  lda.z i+1
  sbc #>$3e8
  bvc !+
  eor #$80
!:
  bmi __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::c#0 = (char)main::i#2 -- vbuaa=_byte_vwsz1 
  lda.z i
  // [5] *main::screen#2 = main::c#0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [6] main::screen#1 = ++ main::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [7] main::i#1 = ++ main::i#2 -- vwsz1=_inc_vwsz1 
  inc.z i
  bne !+
  inc.z i+1
!:
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::screen#2 = main::screen#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

