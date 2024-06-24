  // Commodore 64 PRG executable file
.file [name="literals.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label ch = 'a'
  .label num = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = ch -- _deref_pbuc1=vbuc2 
  lda #ch
  sta SCREEN
  // [1] *(SCREEN+2) = num -- _deref_pbuc1=vbuc2 
  lda #num
  sta SCREEN+2
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // [2] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [2] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [3] (SCREEN+4)[main::i#2] = str[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda str,x
  sta SCREEN+4,x
  // [4] (SCREEN+9)[main::i#2] = nums[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda nums,x
  sta SCREEN+9,x
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=4) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // main::@return
  // [7] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  str: .text "bcde"
  .byte 0
.segment Data
  nums: .byte 2, 3, 4, 5

