  // Commodore 64 PRG executable file
.file [name="bool-function.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a function taking boolean parameter and returning boolean result
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::$0 = main::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [3] isSet::b#0 = main::$0 == 0 -- vboyy=vbuaa_eq_vbuc1 
  eor #0
  beq !+
  lda #1
!:
  eor #1
  tay
  // [4] isSet::i#0 = main::i#2 -- vbuaa=vbuxx 
  txa
  // [5] call isSet
  jsr isSet
  // [6] isSet::return#0 = isSet::return#1
  // main::@5
  // [7] main::$2 = isSet::return#0
  // [8] if(main::$2) goto main::@2 -- vboaa_then_la1 
  cmp #0
  bne __b2
  // main::@4
  // [9] main::screen[main::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta screen,x
  // main::@3
__b3:
  // [10] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] if(main::i#1!=$65) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // main::@return
  // [12] return 
  rts
  // main::@2
__b2:
  // [13] main::screen[main::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta screen,x
  jmp __b3
}

    // code segment
.segment Code
  // isSet
// Determine whether to set a char to '*.
// Returns true if i&8!=0 or b=true
// __register(A) bool isSet(__register(A) char i, __register(Y) bool b)
isSet: {

    // constants

    // variables

    // [14] isSet::$0 = isSet::i#0 & 8 -- vbuaa=vbuaa_band_vbuc1 
  and #8
  // [15] isSet::$1 = isSet::$0 != 0 -- vboaa=vbuaa_neq_vbuc1 
  eor #0
  beq !+
  lda #1
!:
  // [16] isSet::return#1 = isSet::b#0 || isSet::$1 -- vboaa=vboyy_or_vboaa 
  sty.z $ff
  ora.z $ff
  // isSet::@return
  // [17] return 
  rts
}

    // File Data Internal or Ignore

