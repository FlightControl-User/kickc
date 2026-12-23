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
    // [15] letter_e::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_e.letter_e.c
  // [16] callexecute letter_e  -- call_var_near 
  jsr alphabet_e.letter_e
  // [17] main::$0 = letter_e::return -- vbuaa=vbuz1 
  lda.z alphabet_e.letter_e.return
  // [18] *screen = main::$0 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [19] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [20] letter_d::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_d.letter_d.c
  // [21] callexecute letter_d  -- call_var_near 
  jsr alphabet_d.letter_d
  // [22] main::$1 = letter_d::return -- vbuaa=vbuz1 
  lda.z alphabet_d.letter_d.return
  // [23] *screen = main::$1 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [24] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [25] letter_c::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_c.letter_c.c
  // [26] callexecute letter_c  -- call_var_near 
  jsr alphabet_c.letter_c
  // [27] main::$2 = letter_c::return -- vbuaa=vbuz1 
  lda.z alphabet_c.letter_c.return
  // [28] *screen = main::$2 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [29] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [30] letter_b::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_b.letter_b.c
  // [31] callexecute letter_b  -- call_var_near 
  jsr alphabet_b.letter_b
  // [32] main::$3 = letter_b::return -- vbuaa=vbuz1 
  lda.z alphabet_b.letter_b.return
  // [33] *screen = main::$3 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [34] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [35] letter_a::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_a.letter_a.c
  // [36] callexecute letter_a  -- call_var_near 
  jsr alphabet_a.letter_a
  // [37] main::$4 = letter_a::return -- vbuaa=vbuz1 
  lda.z alphabet_a.letter_a.return
  // [38] *screen = main::$4 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [39] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // [40] letter_a::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_a.letter_a.c
  // [41] callexecute letter_a  -- call_var_near 
  jsr alphabet_a.letter_a
  // [42] main::$5 = letter_a::return -- vbuz1=vbuz2 
  lda.z alphabet_a.letter_a.return
  sta.z main__5
  // [43] letter_b::c = main::letter -- vbuz1=vbuc1 
  lda #letter
  sta.z alphabet_b.letter_b.c
  // [44] callexecute letter_b  -- call_var_near 
  jsr alphabet_b.letter_b
  // [45] main::$6 = letter_b::return -- vbuaa=vbuz1 
  lda.z alphabet_b.letter_b.return
  // [46] main::$7 = main::$5 + main::$6 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z main__5
  // [47] *screen = main::$7 -- _deref_pbuz1=vbuaa 
  ldy #0
  sta (screen),y
  // [48] screen = ++ screen -- pbuz1=_inc_pbuz1 
  inc.z screen
  bne !+
  inc.z screen+1
!:
  // main::@return
  // [49] return 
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
  // [3] call __alphabet_a_start
  // [60] phi from __start::@1 to __alphabet_a_start [phi:__start::@1->__alphabet_a_start]
  jsr alphabet_a.__alphabet_a_start
  // [4] phi from __start::@1 to __start::@2 [phi:__start::@1->__start::@2]
  // __start::@2
  // [5] call __alphabet_b_start
  // [62] phi from __start::@2 to __alphabet_b_start [phi:__start::@2->__alphabet_b_start]
  jsr alphabet_b.__alphabet_b_start
  // [6] phi from __start::@2 to __start::@3 [phi:__start::@2->__start::@3]
  // __start::@3
  // [7] call __alphabet_c_start
  // [64] phi from __start::@3 to __alphabet_c_start [phi:__start::@3->__alphabet_c_start]
  jsr alphabet_c.__alphabet_c_start
  // [8] phi from __start::@3 to __start::@4 [phi:__start::@3->__start::@4]
  // __start::@4
  // [9] call __alphabet_d_start
  // [66] phi from __start::@4 to __alphabet_d_start [phi:__start::@4->__alphabet_d_start]
  jsr alphabet_d.__alphabet_d_start
  // [10] phi from __start::@4 to __start::@5 [phi:__start::@4->__start::@5]
  // __start::@5
  // [11] call __alphabet_e_start
  // [68] phi from __start::@5 to __alphabet_e_start [phi:__start::@5->__alphabet_e_start]
  jsr alphabet_e.__alphabet_e_start
  // [12] phi from __start::@5 to __start::@6 [phi:__start::@5->__start::@6]
  // __start::@6
  // [13] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [14] return 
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
    // [2] letter_d::c = letter_e::c -- vbuz1=vbuz2 
  lda.z c
  sta.z alphabet_d.letter_d.c
  // [3] callexecute letter_d  -- call_var_near 
  jsr alphabet_d.letter_d
  // [4] letter_e::$0 = letter_d::return -- vbuxx=vbuz1 
  ldx.z alphabet_d.letter_d.return
  // [5] letter_e::$1 = letter_e::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [6] letter_e::return = letter_e::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_e::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // __alphabet_e_start
// void alphabet_e.__alphabet_e_start()
__alphabet_e_start: {

    // constants

    // variables

    // __alphabet_e_start::@return
  // [1] return 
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
    // [20] letter_a::$0 = letter_a::c + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z c
  inx
  // [21] letter_a::return = letter_a::$0 -- vbuz1=vbuxx 
  stx.z return
  // letter_a::@return
  // [22] return 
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
    // [14] letter_a::c = letter_b::c
  // [15] callexecute letter_a  -- call_vprc1 
  jsr letter_a
  // [16] letter_b::$0 = letter_a::return -- vbuxx=vbuz1 
  ldx.z letter_a.return
  // [17] letter_b::$1 = letter_b::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [18] letter_b::return = letter_b::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_b::@return
  // [19] return 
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
    // [8] letter_b::c = letter_c::c
  // [9] callexecute letter_b  -- call_vprc1 
  jsr letter_b
  // [10] letter_c::$0 = letter_b::return -- vbuxx=vbuz1 
  ldx.z letter_b.return
  // [11] letter_c::$1 = letter_c::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [12] letter_c::return = letter_c::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_c::@return
  // [13] return 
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
    // [2] letter_c::c = letter_d::c -- vbuz1=vbuz2 
  lda.z c
  sta.z letter_c.c
  // [3] callexecute letter_c  -- call_vprc1 
  jsr letter_c
  // [4] letter_d::$0 = letter_c::return -- vbuxx=vbuz1 
  ldx.z letter_c.return
  // [5] letter_d::$1 = letter_d::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [6] letter_d::return = letter_d::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_d::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // __alphabet_d_start
// void alphabet_d.__alphabet_d_start()
__alphabet_d_start: {

    // constants

    // variables

    // __alphabet_d_start::@return
  // [1] return 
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
    // [2] letter_a::$0 = letter_a::c + 1 -- vbuxx=vbuz1_plus_1 
  ldx.z c
  inx
  // [3] letter_a::return = letter_a::$0 -- vbuz1=vbuxx 
  stx.z return
  // letter_a::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // __alphabet_a_start
// void alphabet_a.__alphabet_a_start()
__alphabet_a_start: {

    // constants

    // variables

    // __alphabet_a_start::@return
  // [1] return 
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
    // [2] letter_b::c = letter_c::c -- vbuz1=vbuz2 
  lda.z c
  sta.z alphabet_b.letter_b.c
  // [3] callexecute letter_b  -- call_var_near 
  jsr alphabet_b.letter_b
  // [4] letter_c::$0 = letter_b::return -- vbuxx=vbuz1 
  ldx.z alphabet_b.letter_b.return
  // [5] letter_c::$1 = letter_c::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [6] letter_c::return = letter_c::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_c::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // __alphabet_c_start
// void alphabet_c.__alphabet_c_start()
__alphabet_c_start: {

    // constants

    // variables

    // __alphabet_c_start::@return
  // [1] return 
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
    // [2] letter_a::c = letter_b::c -- vbuz1=vbuz2 
  lda.z c
  sta.z alphabet_a.letter_a.c
  // [3] callexecute letter_a  -- call_var_near 
  jsr alphabet_a.letter_a
  // [4] letter_b::$0 = letter_a::return -- vbuxx=vbuz1 
  ldx.z alphabet_a.letter_a.return
  // [5] letter_b::$1 = letter_b::$0 + 1 -- vbuxx=vbuxx_plus_1 
  inx
  // [6] letter_b::return = letter_b::$1 -- vbuz1=vbuxx 
  stx.z return
  // letter_b::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // __alphabet_b_start
// void alphabet_b.__alphabet_b_start()
__alphabet_b_start: {

    // constants

    // variables

    // __alphabet_b_start::@return
  // [1] return 
  rts
}

    // Exported Global Data

} // namespace
