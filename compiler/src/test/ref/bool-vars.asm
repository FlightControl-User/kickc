  // Commodore 64 PRG executable file
.file [name="bool-vars.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A test of boolean conditions using && || and !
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

    // [1] call bool_and
  // [9] phi from main to bool_and [phi:main->bool_and]
  jsr bool_and
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call bool_or
  // [19] phi from main::@1 to bool_or [phi:main::@1->bool_or]
  jsr bool_or
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [5] call bool_not
  // [29] phi from main::@2 to bool_not [phi:main::@2->bool_not]
  jsr bool_not
  // [6] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // main::@3
  // [7] call bool_complex
  // [39] phi from main::@3 to bool_complex [phi:main::@3->bool_complex]
  jsr bool_complex
  // main::@return
  // [8] return 
  rts
}

    // code segment
.segment Code
  // bool_and
// void bool_and()
bool_and: {

    // constants
  .label screen = $400

    // variables

    // [10] phi from bool_and to bool_and::@1 [phi:bool_and->bool_and::@1]
  // [10] phi bool_and::i#2 = 0 [phi:bool_and->bool_and::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [10] phi from bool_and::@3 to bool_and::@1 [phi:bool_and::@3->bool_and::@1]
  // [10] phi bool_and::i#2 = bool_and::i#1 [phi:bool_and::@3->bool_and::@1#0] -- register_copy 
  // bool_and::@1
__b1:
  // [11] bool_and::$1 = bool_and::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [12] if(bool_and::i#2>=$a) goto bool_and::@4 -- vbuxx_ge_vbuc1_then_la1 
  cpx #$a
  bcs __b4
  // bool_and::@5
  // [13] if(bool_and::$1==0) goto bool_and::@2 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b2
  // bool_and::@4
__b4:
  // [14] bool_and::screen[bool_and::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta screen,x
  // bool_and::@3
__b3:
  // [15] bool_and::i#1 = ++ bool_and::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [16] if(bool_and::i#1!=$15) goto bool_and::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$15
  bne __b1
  // bool_and::@return
  // [17] return 
  rts
  // bool_and::@2
__b2:
  // [18] bool_and::screen[bool_and::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta screen,x
  jmp __b3
}

    // code segment
.segment Code
  // bool_or
// void bool_or()
bool_or: {

    // constants
  .label screen = $428

    // variables

    // [20] phi from bool_or to bool_or::@1 [phi:bool_or->bool_or::@1]
  // [20] phi bool_or::i#2 = 0 [phi:bool_or->bool_or::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [20] phi from bool_or::@3 to bool_or::@1 [phi:bool_or::@3->bool_or::@1]
  // [20] phi bool_or::i#2 = bool_or::i#1 [phi:bool_or::@3->bool_or::@1#0] -- register_copy 
  // bool_or::@1
__b1:
  // [21] bool_or::$1 = bool_or::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [22] if(bool_or::i#2<$a) goto bool_or::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // bool_or::@5
  // [23] if(bool_or::$1==0) goto bool_or::@2 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b2
  // bool_or::@4
  // [24] bool_or::screen[bool_or::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta screen,x
  // bool_or::@3
__b3:
  // [25] bool_or::i#1 = ++ bool_or::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [26] if(bool_or::i#1!=$15) goto bool_or::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$15
  bne __b1
  // bool_or::@return
  // [27] return 
  rts
  // bool_or::@2
__b2:
  // [28] bool_or::screen[bool_or::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta screen,x
  jmp __b3
}

    // code segment
.segment Code
  // bool_not
// void bool_not()
bool_not: {

    // constants
  .label screen = $450

    // variables

    // [30] phi from bool_not to bool_not::@1 [phi:bool_not->bool_not::@1]
  // [30] phi bool_not::i#2 = 0 [phi:bool_not->bool_not::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [30] phi from bool_not::@3 to bool_not::@1 [phi:bool_not::@3->bool_not::@1]
  // [30] phi bool_not::i#2 = bool_not::i#1 [phi:bool_not::@3->bool_not::@1#0] -- register_copy 
  // bool_not::@1
__b1:
  // [31] bool_not::$1 = bool_not::i#2 & 1 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #1
  // [32] if(bool_not::i#2<$a) goto bool_not::@4 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b4
  // bool_not::@5
  // [33] if(bool_not::$1==0) goto bool_not::@4 -- vbuaa_eq_0_then_la1 
  cmp #0
  beq __b4
  // bool_not::@2
  // [34] bool_not::screen[bool_not::i#2] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta screen,x
  // bool_not::@3
__b3:
  // [35] bool_not::i#1 = ++ bool_not::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [36] if(bool_not::i#1!=$15) goto bool_not::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$15
  bne __b1
  // bool_not::@return
  // [37] return 
  rts
  // bool_not::@4
__b4:
  // [38] bool_not::screen[bool_not::i#2] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta screen,x
  jmp __b3
}

    // code segment
.segment Code
  // bool_complex
// void bool_complex()
bool_complex: {

    // constants
  .label screen = $478

    // variables

    // [40] phi from bool_complex to bool_complex::@1 [phi:bool_complex->bool_complex::@1]
  // [40] phi bool_complex::i#2 = 0 [phi:bool_complex->bool_complex::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [40] phi from bool_complex::@3 to bool_complex::@1 [phi:bool_complex::@3->bool_complex::@1]
  // [40] phi bool_complex::i#2 = bool_complex::i#1 [phi:bool_complex::@3->bool_complex::@1#0] -- register_copy 
  // bool_complex::@1
__b1:
  // [41] bool_complex::o1#0 = bool_complex::i#2 < $a -- vboxx=vbuyy_lt_vbuc1 
  cpy #$a
  lda #0
  rol
  eor #1
  tax
  // [42] bool_complex::$1 = bool_complex::i#2 & 1 -- vbuaa=vbuyy_band_vbuc1 
  tya
  and #1
  // [43] bool_complex::o2#0 = bool_complex::$1 == 0 -- vboaa=vbuaa_eq_vbuc1 
  eor #0
  beq !+
  lda #1
!:
  eor #1
  // [44] if(bool_complex::o1#0) goto bool_complex::@6 -- vboxx_then_la1 
  cpx #0
  bne __b6
  jmp __b5
  // bool_complex::@6
__b6:
  // [45] if(bool_complex::o2#0) goto bool_complex::@2 -- vboaa_then_la1 
  cmp #0
  bne __b2
  // bool_complex::@5
__b5:
  // [46] if(bool_complex::o1#0) goto bool_complex::@4 -- vboxx_then_la1 
  cpx #0
  bne __b4
  // bool_complex::@7
  // [47] if(bool_complex::o2#0) goto bool_complex::@4 -- vboaa_then_la1 
  cmp #0
  bne __b4
  // bool_complex::@2
__b2:
  // [48] bool_complex::screen[bool_complex::i#2] = '*' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'*'
  sta screen,y
  // bool_complex::@3
__b3:
  // [49] bool_complex::i#1 = ++ bool_complex::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [50] if(bool_complex::i#1!=$15) goto bool_complex::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$15
  bne __b1
  // bool_complex::@return
  // [51] return 
  rts
  // bool_complex::@4
__b4:
  // [52] bool_complex::screen[bool_complex::i#2] = ' ' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #' '
  sta screen,y
  jmp __b3
}

    // File Data Internal or Ignore

