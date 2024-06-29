  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-8.prg", type="prg", segments="Program"]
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
  .label msg = 3
    // code segment
.segment Code
  // do10
// void do10(void (*fn)())
do10: {

    // constants

    // variables

  .label i = 5
    // [19] phi from do10 to do10::@1 [phi:do10->do10::@1]
  // [19] phi do10::i#2 = 0 [phi:do10->do10::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [19] phi from do10::@2 to do10::@1 [phi:do10::@2->do10::@1]
  // [19] phi do10::i#2 = do10::i#1 [phi:do10::@2->do10::@1#0] -- register_copy 
  // do10::@1
__b1:
  // [20] callexecute hello  -- call_vprc1 
  jsr hello
  // do10::@2
  // [21] do10::i#1 = ++ do10::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [22] if(do10::i#1!=$a) goto do10::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$a
  cmp.z i
  bne __b1
  // do10::@return
  // [23] return 
  rts
}

    // code segment
.segment Code
  // hello
// void hello()
hello: {

    // constants

    // variables

    // [7] phi from hello to hello::@1 [phi:hello->hello::@1]
  // [7] phi hello::i#2 = 0 [phi:hello->hello::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [7] phi from hello::@1 to hello::@1 [phi:hello::@1->hello::@1]
  // [7] phi hello::i#2 = hello::i#1 [phi:hello::@1->hello::@1#0] -- register_copy 
  // hello::@1
__b1:
  // [8] SCREEN[idx] = msg[hello::i#2] -- pbuc1_derefidx_vbuz1=pbuz2_derefidx_vbuyy 
  lda (msg),y
  ldx.z idx
  sta SCREEN,x
  // [9] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [10] hello::i#1 = ++ hello::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [11] if(0!=msg[hello::i#1]) goto hello::@1 -- 0_neq_pbuz1_derefidx_vbuyy_then_la1 
  lda (msg),y
  cmp #0
  bne __b1
  // hello::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [13] msg = msg1 -- pbuz1=pbuc1 
  lda #<msg1
  sta.z msg
  lda #>msg1
  sta.z msg+1
  // [14] call do10
  // [18] phi from main to do10 [phi:main->do10]
  jsr do10
  // main::@1
  // [15] msg = msg2 -- pbuz1=pbuc1 
  lda #<msg2
  sta.z msg
  lda #>msg2
  sta.z msg+1
  // [16] call do10
  // [18] phi from main::@1 to do10 [phi:main::@1->do10]
  jsr do10
  // main::@return
  // [17] return 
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
  // [1] msg = (char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z msg
  sta.z msg+1
  // [2] idx = 0 -- vbuz1=vbuc1 
  sta.z idx
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg1: .text "hello "
  .byte 0
.segment Data
  msg2: .text "world "
  .byte 0

