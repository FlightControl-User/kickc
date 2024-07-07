  // Commodore 64 PRG executable file
.file [name="alphabet-a.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
  // Global constants and variables

    // constants

    // variables

  .label screen = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const letter = 0

    // variables

  .label main__5 = $e
    // [5] letter_e::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_e.letter_e.c
  // [6] callexecute letter_e  -- call_var_near 
  jsr alphabet_e.letter_e
  // [7] main::$0 = letter_e::return -- vbuaa=vbuz1 
  lda.z alphabet_e.letter_e.return
  // [8] *screen = main::$0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [9] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [10] letter_d::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_d.letter_d.c
  // [11] callexecute letter_d  -- call_var_near 
  jsr alphabet_d.letter_d
  // [12] main::$1 = letter_d::return -- vbuaa=vbuz1 
  lda.z alphabet_d.letter_d.return
  // [13] *screen = main::$1 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [14] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [15] letter_c::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_c.letter_c.c
  // [16] callexecute letter_c  -- call_var_near 
  jsr alphabet_c.letter_c
  // [17] main::$2 = letter_c::return -- vbuaa=vbuz1 
  lda.z alphabet_c.letter_c.return
  // [18] *screen = main::$2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [19] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [20] letter_b::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_b.letter_b.c
  // [21] callexecute letter_b  -- call_var_near 
  jsr alphabet_b.letter_b
  // [22] main::$3 = letter_b::return -- vbuaa=vbuz1 
  lda.z alphabet_b.letter_b.return
  // [23] *screen = main::$3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [24] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [25] letter_a::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_a.letter_a.c
  // [26] callexecute letter_a  -- call_var_near 
  jsr alphabet_a.letter_a
  // [27] main::$4 = letter_a::return -- vbuaa=vbuz1 
  lda.z alphabet_a.letter_a.return
  // [28] *screen = main::$4 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [29] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [30] letter_a::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_a.letter_a.c
  // [31] callexecute letter_a  -- call_var_near 
  jsr alphabet_a.letter_a
  // [32] main::$5 = letter_a::return -- vbuz1=vbuz2 
  lda.z alphabet_a.letter_a.return
  sta.z main__5
  // [33] letter_b::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_b.letter_b.c
  // [34] callexecute letter_b  -- call_var_near 
  jsr alphabet_b.letter_b
  // [35] main::$6 = letter_b::return -- vbuaa=vbuz1 
  lda.z alphabet_b.letter_b.return
  // [36] main::$7 = main::$5 + main::$6 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z main__5
  // [37] *screen = main::$7 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [38] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [39] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] screen = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z screen
  lda #>$400
  sta.z screen+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

.namespace alphabet_e {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // letter_e
// __zp(3) char alphabet_e.letter_e(__zp(5) char c)
letter_e: {

    // constants

    // variables

  .label c = $a
  .label return = $b
    // [0] letter_d::c = letter_e::c -- vbuz1=vbuz2 
  lda.z c
  sta.z alphabet_d.letter_d.c
  // [1] callexecute letter_d  -- call_var_near 
  jsr alphabet_d.letter_d
  // [2] letter_e::$0 = letter_d::return -- vbuxx=vbuz1 
  ldx.z alphabet_d.letter_d.return
  // [3] letter_e::$1 = letter_e::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [4] letter_e::return = letter_e::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_e::@return
  // [5] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace alphabet_d {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // letter_a
// __zp(2) char letter_a(__zp(3) char c)
letter_a: {

    // constants

    // variables

  .label c = 4
  .label return = 5
    // [18] letter_a::$0 = letter_a::c + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z c
  inx
  // [19] letter_a::return = letter_a::$0 -- vbuz1=vbuxx 
  stx.z return
  // letter_a::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // letter_b
// __zp(2) char letter_b(__zp(3) char c)
letter_b: {

    // constants

    // variables

  .label c = 4
  .label return = 5
    // [12] letter_a::c = letter_b::c
  // [13] callexecute letter_a  -- call_vprc1 
  jsr letter_a
  // [14] letter_b::$0 = letter_a::return -- vbuxx=vbuz1 
  ldx.z letter_a.return
  // [15] letter_b::$1 = letter_b::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [16] letter_b::return = letter_b::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_b::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // letter_c
// __zp(2) char letter_c(__zp(3) char c)
letter_c: {

    // constants

    // variables

  .label c = 4
  .label return = 5
    // [6] letter_b::c = letter_c::c
  // [7] callexecute letter_b  -- call_vprc1 
  jsr letter_b
  // [8] letter_c::$0 = letter_b::return -- vbuxx=vbuz1 
  ldx.z letter_b.return
  // [9] letter_c::$1 = letter_c::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [10] letter_c::return = letter_c::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_c::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // letter_d
// __zp(3) char alphabet_d.letter_d(__zp(2) char c)
letter_d: {

    // constants

    // variables

  .label c = 5
  .label return = 4
    // [0] letter_c::c = letter_d::c -- vbuz1=vbuz2 
  lda.z c
  sta.z letter_c.c
  // [1] callexecute letter_c  -- call_vprc1 
  jsr letter_c
  // [2] letter_d::$0 = letter_c::return -- vbuxx=vbuz1 
  ldx.z letter_c.return
  // [3] letter_d::$1 = letter_d::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [4] letter_d::return = letter_d::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_d::@return
  // [5] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace alphabet_a {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // letter_a
// __zp(2) char alphabet_a.letter_a(__zp(3) char c)
letter_a: {

    // constants

    // variables

  .label c = 6
  .label return = 7
    // [0] letter_a::$0 = letter_a::c + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z c
  inx
  // [1] letter_a::return = letter_a::$0 -- vbuz1=vbuxx 
  stx.z return
  // letter_a::@return
  // [2] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace alphabet_c {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // letter_c
// __zp(3) char alphabet_c.letter_c(__zp(5) char c)
letter_c: {

    // constants

    // variables

  .label c = $c
  .label return = $d
    // [0] letter_b::c = letter_c::c -- vbuz1=vbuz2 
  lda.z c
  sta.z alphabet_b.letter_b.c
  // [1] callexecute letter_b  -- call_var_near 
  jsr alphabet_b.letter_b
  // [2] letter_c::$0 = letter_b::return -- vbuxx=vbuz1 
  ldx.z alphabet_b.letter_b.return
  // [3] letter_c::$1 = letter_c::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [4] letter_c::return = letter_c::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_c::@return
  // [5] return 
  rts
}

    // Exported Global Data

} // namespace
.namespace alphabet_b {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // letter_b
// __zp(4) char alphabet_b.letter_b(__zp(5) char c)
letter_b: {

    // constants

    // variables

  .label c = 8
  .label return = 9
    // [0] letter_a::c = letter_b::c -- vbuz1=vbuz2 
  lda.z c
  sta.z alphabet_a.letter_a.c
  // [1] callexecute letter_a  -- call_var_near 
  jsr alphabet_a.letter_a
  // [2] letter_b::$0 = letter_a::return -- vbuxx=vbuz1 
  ldx.z alphabet_a.letter_a.return
  // [3] letter_b::$1 = letter_b::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [4] letter_b::return = letter_b::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_b::@return
  // [5] return 
  rts
}

    // Exported Global Data

} // namespace
