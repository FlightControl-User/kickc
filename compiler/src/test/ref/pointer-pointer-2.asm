  // Commodore 64 PRG executable file
.file [name="pointer-pointer-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests pointer to pointer in a more complex setup
  // Global constants and variables

    // constants

    // variables

  .label textid = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label screen = 3
  .label text = 5
    // [0] main::text = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z text
  sta.z text+1
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#5 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  tax
  // [1] phi main::screen#4 = (char *) 1024 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi textid#13 = 0 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  txa
  sta.z textid
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::i#5 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  // [1] phi main::screen#4 = main::screen#2 [phi:main::@4->main::@1#1] -- register_copy 
  // [1] phi textid#13 = textid#10 [phi:main::@4->main::@1#2] -- register_copy 
  // main::@1
__b1:
  // [2] call nexttext
  jsr nexttext
  // [3] phi from main::@1 main::@3 to main::@2 [phi:main::@1/main::@3->main::@2]
  // [3] phi main::screen#2 = main::screen#4 [phi:main::@1/main::@3->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [4] if(0!=*main::text) goto main::@3 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (text),y
  cmp #0
  bne __b3
  // main::@4
  // [5] main::i#1 = ++ main::i#5 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=$15) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$15
  bne __b1
  // main::@return
  // [7] return 
  rts
  // main::@3
__b3:
  // [8] *main::screen#2 = *main::text -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (text),y
  sta (screen),y
  // [9] main::screen#1 = ++ main::screen#2 -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [10] main::text = ++ main::text -- pbuz1=_inc_pbuz1 
  inc.z text
  bne !+
  inc.z text+1
!:
  jmp __b2
}

    // code segment
.segment Code
  // nexttext
// Choose the next text to show - by updating the text pointer pointed to by the passed pointer to a pointer
// void nexttext(char **textp)
nexttext: {

    // constants
  .label textp = main.text

    // variables

    // [11] nexttext::$0 = textid#13 & 1 -- vbuaa=vbuz1_band_vbuc1 
  lda #1
  and.z textid
  // [12] textid#10 = ++ textid#13 -- vbuz1=_inc_vbuz1 
  inc.z textid
  // [13] if(nexttext::$0==0) goto nexttext::@1 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b1
  // nexttext::@2
  // [14] *nexttext::textp#0 = text2 -- _deref_qbuc1=pbuc2 
  lda #<text2
  sta.z textp
  lda #>text2
  sta.z textp+1
  // nexttext::@return
  // [15] return 
  rts
  // nexttext::@1
__b1:
  // [16] *nexttext::textp#0 = text1 -- _deref_qbuc1=pbuc2 
  lda #<text1
  sta.z textp
  lda #>text1
  sta.z textp+1
  rts
}

    // File Data Internal or Ignore
.segment Data
  text1: .text "camelot "
  .byte 0
.segment Data
  text2: .text "rex "
  .byte 0

