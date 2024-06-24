  // Commodore 64 PRG executable file
.file [name="bresenham.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label STAR = $51
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const x0 = 4
  .const y0 = 4
  .const x1 = $27
  .const y1 = $18
  .const xd = x1-x0
  .const yd = y1-y0

    // variables

  .label cursor = 2
  .label x = 4
  .label y = 5
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::y#2 = main::y0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #y0
  sta.z y
  // [1] phi main::e#3 = main::yd#0/2 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #yd/2
  // [1] phi main::x#2 = main::x0 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  lda #x0
  sta.z x
  // [1] phi main::cursor#3 = SCREEN+main::y0*$28+main::x0 [phi:main->main::@1#3] -- pbuz1=pbuc1 
  lda #<SCREEN+y0*$28+x0
  sta.z cursor
  lda #>SCREEN+y0*$28+x0
  sta.z cursor+1
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::y#2 = main::y#4 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::e#3 = main::e#5 [phi:main::@2->main::@1#1] -- register_copy 
  // [1] phi main::x#2 = main::x#1 [phi:main::@2->main::@1#2] -- register_copy 
  // [1] phi main::cursor#3 = main::cursor#5 [phi:main::@2->main::@1#3] -- register_copy 
  // main::@1
__b1:
  // [2] *main::cursor#3 = STAR -- _deref_pbuz1=vbuc1 
  lda #STAR
  ldy #0
  sta (cursor),y
  // [3] main::x#1 = main::x#2 + 1 -- vbuz1=vbuz1_plus_1 
  inc.z x
  // [4] main::cursor#1 = main::cursor#3 + 1 -- pbuz1=pbuz1_plus_1 
  inc.z cursor
  bne !+
  inc.z cursor+1
!:
  // [5] main::e#1 = main::e#3 + main::yd#0 -- vbuxx=vbuxx_plus_vbuc1 
  txa
  axs #-[yd]
  // [6] if(main::xd#0>main::e#1) goto main::@2 -- vbuc1_gt_vbuxx_then_la1 
  cpx #xd
  bcc __b2
  // main::@3
  // [7] main::y#1 = main::y#2 + 1 -- vbuz1=vbuz1_plus_1 
  inc.z y
  // [8] main::cursor#2 = main::cursor#1 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z cursor
  sta.z cursor
  bcc !+
  inc.z cursor+1
!:
  // [9] main::e#2 = main::e#1 - main::xd#0 -- vbuxx=vbuxx_minus_vbuc1 
  txa
  axs #xd
  // [10] phi from main::@1 main::@3 to main::@2 [phi:main::@1/main::@3->main::@2]
  // [10] phi main::y#4 = main::y#2 [phi:main::@1/main::@3->main::@2#0] -- register_copy 
  // [10] phi main::e#5 = main::e#1 [phi:main::@1/main::@3->main::@2#1] -- register_copy 
  // [10] phi main::cursor#5 = main::cursor#1 [phi:main::@1/main::@3->main::@2#2] -- register_copy 
  // main::@2
__b2:
  // [11] if(main::x#1<main::x1+1) goto main::@1 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #x1+1
  bcc __b1
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

