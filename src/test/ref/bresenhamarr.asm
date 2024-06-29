  // Commodore 64 PRG executable file
.file [name="bresenhamarr.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const STAR = $51
  .const x0 = 0
  .const y0 = 0
  .const x1 = $27
  .const y1 = $18
  .label screen = $400

    // variables

  .label idx = 2
  .label main__15 = 4
  .label x = 6
  .label y = 7
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::y#2 = main::y0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #y0
  sta.z y
  // [1] phi main::e#3 = main::y1/2 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #y1/2
  // [1] phi main::x#2 = main::x0 [phi:main->main::@1#2] -- vbuz1=vbuc1 
  lda #x0
  sta.z x
  // [1] phi main::idx#3 = 0 [phi:main->main::@1#3] -- vwuz1=vbuc1 
  lda #<0
  sta.z idx
  sta.z idx+1
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::y#2 = main::y#4 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::e#3 = main::e#5 [phi:main::@2->main::@1#1] -- register_copy 
  // [1] phi main::x#2 = main::x#1 [phi:main::@2->main::@1#2] -- register_copy 
  // [1] phi main::idx#3 = main::idx#5 [phi:main::@2->main::@1#3] -- register_copy 
  // main::@1
__b1:
  // [2] main::$15 = main::screen + main::idx#3 -- pbuz1=pbuc1_plus_vwuz2 
  lda.z idx
  clc
  adc #<screen
  sta.z main__15
  lda.z idx+1
  adc #>screen
  sta.z main__15+1
  // [3] *main::$15 = main::STAR -- _deref_pbuz1=vbuc1 
  lda #STAR
  ldy #0
  sta (main__15),y
  // [4] main::x#1 = main::x#2 + 1 -- vbuz1=vbuz1_plus_1 
  inc.z x
  // [5] main::idx#1 = main::idx#3 + 1 -- vwuz1=vwuz1_plus_1 
  inc.z idx
  bne !+
  inc.z idx+1
!:
  // [6] main::e#1 = main::e#3 + main::y1 -- vbuxx=vbuxx_plus_vbuc1 
  txa
  axs #-[y1]
  // [7] if(main::x1>=main::e#1) goto main::@2 -- vbuc1_ge_vbuxx_then_la1 
  cpx #x1
  bcc __b2
  beq __b2
  // main::@3
  // [8] main::y#1 = main::y#2 + 1 -- vbuz1=vbuz1_plus_1 
  inc.z y
  // [9] main::idx#2 = main::idx#1 + $28 -- vwuz1=vwuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z idx
  sta.z idx
  bcc !+
  inc.z idx+1
!:
  // [10] main::e#2 = main::e#1 - main::x1 -- vbuxx=vbuxx_minus_vbuc1 
  txa
  axs #x1
  // [11] phi from main::@1 main::@3 to main::@2 [phi:main::@1/main::@3->main::@2]
  // [11] phi main::y#4 = main::y#2 [phi:main::@1/main::@3->main::@2#0] -- register_copy 
  // [11] phi main::e#5 = main::e#1 [phi:main::@1/main::@3->main::@2#1] -- register_copy 
  // [11] phi main::idx#5 = main::idx#1 [phi:main::@1/main::@3->main::@2#2] -- register_copy 
  // main::@2
__b2:
  // [12] if(main::x#1<main::x1+1) goto main::@1 -- vbuz1_lt_vbuc1_then_la1 
  lda.z x
  cmp #x1+1
  bcc __b1
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

