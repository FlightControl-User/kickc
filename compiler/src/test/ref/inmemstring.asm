  // Commodore 64 PRG executable file
.file [name="inmemstring.prg", type="prg", segments="Program"]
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

  .label cursor = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::cursor#2 = SCREEN [phi:main->main::@1#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z cursor
  lda #>SCREEN
  sta.z cursor+1
  // [1] phi main::i#3 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::cursor#2 = main::cursor#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#3 = main::i#4 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] *main::cursor#2 = TEXT[main::i#3] -- _deref_pbuz1=pbuc1_derefidx_vbuxx 
  lda TEXT,x
  ldy #0
  sta (cursor),y
  // [3] main::i#1 = ++ main::i#3 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::i#1!=8) goto main::@3 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b2
  // [6] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [6] phi main::i#4 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [5] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [6] phi from main::@3 to main::@2 [phi:main::@3->main::@2]
  // [6] phi main::i#4 = main::i#1 [phi:main::@3->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [7] main::cursor#1 = ++ main::cursor#2 -- pbuz1=_inc_pbuz1 
  inc.z cursor
  bne !+
  inc.z cursor+1
!:
  // [8] if(main::cursor#1<SCREEN+$3e8) goto main::@1 -- pbuz1_lt_pbuc1_then_la1 
  lda.z cursor+1
  cmp #>SCREEN+$3e8
  bcc __b1
  bne !+
  lda.z cursor
  cmp #<SCREEN+$3e8
  bcc __b1
!:
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  TEXT: .text "camelot "

