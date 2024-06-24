  // Commodore 64 PRG executable file
.file [name="switch-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple switch()-statement - including a continue statement for the enclosing loop
// Expected output 'a1aa1a' (numbers should be inverted)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@5->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#2==1) goto main::@2 -- vbuxx_eq_vbuc1_then_la1 
  cpx #1
  beq __b2
  // main::@6
  // [3] if(main::i#2==4) goto main::@2 -- vbuxx_eq_vbuc1_then_la1 
  cpx #4
  beq __b2
  // main::@3
  // [4] main::SCREEN[main::i#2] = 'a' -- pbuc1_derefidx_vbuxx=vbuc2 
  // No case for 0 & 5
  lda #'a'
  sta SCREEN,x
  // main::@5
__b5:
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [6] if(main::i#1!=6) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // main::@return
  // [7] return 
  rts
  // main::@2
__b2:
  // [8] main::SCREEN[main::i#2] = '1' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'1'
  sta SCREEN,x
  // main::@4
  // [9] main::SCREEN[main::i#2] = main::SCREEN[main::i#2] | $80 -- pbuc1_derefidx_vbuxx=pbuc1_derefidx_vbuxx_bor_vbuc2 
  // Invert the screen character
  lda #$80
  ora SCREEN,x
  sta SCREEN,x
  jmp __b5
}

    // File Data Internal or Ignore

