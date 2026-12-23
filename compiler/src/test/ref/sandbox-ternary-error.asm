  // Commodore 64 PRG executable file
.file [name="sandbox-ternary-error.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates error with nested ternary operator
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
  // [1] phi main::b#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::b#2==0) goto main::@3 -- vbuxx_eq_0_then_la1 
  cpx #0
  beq __b2
  // main::@2
  // [3] if(main::b#2==1) goto main::@4 -- vbuxx_eq_vbuc1_then_la1 
  cpx #1
  beq __b4
  // [5] phi from main::@2 to main::@5 [phi:main::@2->main::@5]
  // [5] phi main::$5 = 'c' [phi:main::@2->main::@5#0] -- vbuaa=vbuc1 
  lda #'c'
  jmp __b3
  // [4] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // main::@4
__b4:
  // [5] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // [5] phi main::$5 = 'b' [phi:main::@4->main::@5#0] -- vbuaa=vbuc1 
  lda #'b'
  // main::@5
  // [6] phi from main::@5 to main::@3 [phi:main::@5->main::@3]
  // [6] phi main::$7 = main::$5 [phi:main::@5->main::@3#0] -- register_copy 
  jmp __b3
  // [6] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
__b2:
  // [6] phi main::$7 = 'a' [phi:main::@1->main::@3#0] -- vbuaa=vbuc1 
  lda #'a'
  // main::@3
__b3:
  // [7] *main::SCREEN = main::$7 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [8] main::b#1 = ++ main::b#2 -- vbuxx=_inc_vbuxx 
  inx
  // [9] if(main::b#1!=3) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #3
  bne __b1
  // main::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

