  // Commodore 64 PRG executable file
.file [name="switch-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple switch()-statement
// Expected output 'd1444d'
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
  // [1] phi main::i#10 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@6 to main::@1 [phi:main::@6->main::@1]
  // [1] phi main::i#10 = main::i#1 [phi:main::@6->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#10==1) goto main::@2 -- vbuxx_eq_vbuc1_then_la1 
  cpx #1
  beq __b2
  // main::@7
  // [3] if(main::i#10==2) goto main::@3 -- vbuxx_eq_vbuc1_then_la1 
  cpx #2
  beq __b3
  // main::@8
  // [4] if(main::i#10==3) goto main::@3 -- vbuxx_eq_vbuc1_then_la1 
  // A case with no body
  cpx #3
  beq __b3
  // main::@9
  // [5] if(main::i#10==4) goto main::@4 -- vbuxx_eq_vbuc1_then_la1 
  cpx #4
  beq __b4
  // main::@5
  // [6] main::SCREEN[main::i#10] = 'd' -- pbuc1_derefidx_vbuxx=vbuc2 
  // No case for 0 & 5
  lda #'d'
  sta SCREEN,x
  // main::@6
__b6:
  // [7] main::i#1 = ++ main::i#10 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::i#1!=6) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // main::@return
  // [9] return 
  rts
  // main::@4
__b4:
  // [10] main::SCREEN[main::i#10] = '4' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'4'
  sta SCREEN,x
  jmp __b6
  // main::@3
__b3:
  // [11] main::SCREEN[main::i#10] = '3' -- pbuc1_derefidx_vbuxx=vbuc2 
  // A case with fall-through
  lda #'3'
  sta SCREEN,x
  jmp __b4
  // main::@2
__b2:
  // [12] main::SCREEN[main::i#10] = '1' -- pbuc1_derefidx_vbuxx=vbuc2 
  // A simple case with a break
  lda #'1'
  sta SCREEN,x
  jmp __b6
}

    // File Data Internal or Ignore

