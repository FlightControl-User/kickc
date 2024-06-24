  // Commodore 64 PRG executable file
.file [name="inline-word.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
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

  .label w = 2
  .label h = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::h#4 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z h
// constant array
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::h#4 = main::h#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::l#2 = 4 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #4
  // [2] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [2] phi main::l#2 = main::l#1 [phi:main::@2->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] main::w#0 = main::his[main::h#4] w= main::l#2 -- vwuz1=pbuc1_derefidx_vbuz2_word_vbuxx 
  ldy.z h
  lda his,y
  sta.z w+1
  stx.z w
  // [4] *((char *)main::w#0) = '*' -- _deref_pbuz1=vbuc1 
  lda #'*'
  ldy #0
  sta (w),y
  // [5] main::l#1 = ++ main::l#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::l#1!=8) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b2
  // main::@3
  // [7] main::h#1 = ++ main::h#4 -- vbuz1=_inc_vbuz1 
  inc.z h
  // [8] if(main::h#1!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z h
  bne __b1
  // main::@return
  // [9] return 
  rts
.segment Data
  his: .byte >SCREEN, >SCREEN+$100, >SCREEN+$200
}

    // File Data Internal or Ignore

