  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests calling into a function pointer with local variables
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // do10
// void do10(void (*fn)())
do10: {

    // constants

    // variables

  .label i = 3
    // [16] phi from do10 to do10::@1 [phi:do10->do10::@1]
  // [16] phi do10::i#2 = 0 [phi:do10->do10::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [16] phi from do10::@2 to do10::@1 [phi:do10::@2->do10::@1]
  // [16] phi do10::i#2 = do10::i#1 [phi:do10::@2->do10::@1#0] -- register_copy 
  // do10::@1
__b1:
  // [17] callexecute hello  -- call_vprc1 
  jsr hello
  // do10::@2
  // [18] do10::i#1 = ++ do10::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [19] if(do10::i#1!=$a) goto do10::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$a
  cmp.z i
  bne __b1
  // do10::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // hello
// void hello()
hello: {

    // constants

    // variables

    // [6] phi from hello to hello::@1 [phi:hello->hello::@1]
  // [6] phi hello::i#2 = 0 [phi:hello->hello::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [6] phi from hello::@1 to hello::@1 [phi:hello::@1->hello::@1]
  // [6] phi hello::i#2 = hello::i#1 [phi:hello::@1->hello::@1#0] -- register_copy 
  // hello::@1
__b1:
  // [7] SCREEN[idx] = msg[hello::i#2] -- pbuc1_derefidx_vbuz1=pbuc2_derefidx_vbuxx 
  lda msg,x
  ldy.z idx
  sta SCREEN,y
  // [8] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [9] hello::i#1 = ++ hello::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] if(0!=msg[hello::i#1]) goto hello::@1 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda msg,x
  cmp #0
  bne __b1
  // hello::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [13] call do10
  // [15] phi from main to do10 [phi:main->do10]
  jsr do10
  // main::@return
  // [14] return 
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
  // [1] idx = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [12] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg: .text "hello "
  .byte 0

