  // Commodore 64 PRG executable file
.file [name="chessboard.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Draws a chess board in the upper left corner of the screen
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

  .label colors = 2
  .label row = 4
  .label screen = 5
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::row#4 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z row
  // [1] phi main::colors#4 = (char *) 55296 [phi:main->main::@1#1] -- pbuz1=pbuc1 
  lda #<$d800
  sta.z colors
  lda #>$d800
  sta.z colors+1
  // [1] phi main::color#5 = 1 [phi:main->main::@1#2] -- vbuxx=vbuc1 
  ldx #1
  // [1] phi main::screen#4 = (char *) 1024 [phi:main->main::@1#3] -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::row#4 = main::row#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::colors#4 = main::colors#1 [phi:main::@3->main::@1#1] -- register_copy 
  // [1] phi main::color#5 = main::color#2 [phi:main::@3->main::@1#2] -- register_copy 
  // [1] phi main::screen#4 = main::screen#1 [phi:main::@3->main::@1#3] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::color#3 = main::color#5 [phi:main::@1->main::@2#0] -- register_copy 
  // [2] phi main::column#2 = 0 [phi:main::@1->main::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // [2] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [2] phi main::color#3 = main::color#1 [phi:main::@2->main::@2#0] -- register_copy 
  // [2] phi main::column#2 = main::column#1 [phi:main::@2->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [3] main::screen#4[main::column#2] = $a0 -- pbuz1_derefidx_vbuyy=vbuc1 
  lda #$a0
  sta (screen),y
  // [4] main::colors#4[main::column#2] = main::color#3 -- pbuz1_derefidx_vbuyy=vbuxx 
  txa
  sta (colors),y
  // [5] main::color#1 = main::color#3 ^ 1 -- vbuxx=vbuxx_bxor_vbuc1 
  txa
  eor #1
  tax
  // [6] main::column#1 = ++ main::column#2 -- vbuyy=_inc_vbuyy 
  iny
  // [7] if(main::column#1!=8) goto main::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #8
  bne __b2
  // main::@3
  // [8] main::color#2 = main::color#1 ^ 1 -- vbuxx=vbuxx_bxor_vbuc1 
  txa
  eor #1
  tax
  // [9] main::screen#1 = main::screen#4 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z screen
  sta.z screen
  bcc !+
  inc.z screen+1
!:
  // [10] main::colors#1 = main::colors#4 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z colors
  sta.z colors
  bcc !+
  inc.z colors+1
!:
  // [11] main::row#1 = ++ main::row#4 -- vbuz1=_inc_vbuz1 
  inc.z row
  // [12] if(main::row#1!=8) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #8
  cmp.z row
  bne __b1
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

