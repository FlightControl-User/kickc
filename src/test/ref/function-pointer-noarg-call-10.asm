  // Commodore 64 PRG executable file
.file [name="function-pointer-noarg-call-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests calling into different function pointers which call a common sub-method
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // do10
// void do10(__zp(6) void (*fn)())
do10: {

    // constants

    // variables

  .label fn = 3
  .label i = 5
    // [24] phi from do10 to do10::@1 [phi:do10->do10::@1]
  // [24] phi do10::i#2 = 0 [phi:do10->do10::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // [24] phi from do10::@2 to do10::@1 [phi:do10::@2->do10::@1]
  // [24] phi do10::i#2 = do10::i#1 [phi:do10::@2->do10::@1#0] -- register_copy 
  // do10::@1
__b1:
  // [25] callexecute *do10::fn#3  -- call__deref_pprz1 
  jsr icall1
  // do10::@2
  // [26] do10::i#1 = ++ do10::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [27] if(do10::i#1!=$a) goto do10::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$a
  cmp.z i
  bne __b1
  // do10::@return
  // [28] return 
  rts
icall1:
  jmp (fn)
}

    // code segment
.segment Code
  // hello
// void hello()
hello: {

    // constants

    // variables

    // [9] call print
  // [16] phi from hello to print [phi:hello->print]
  // [16] phi print::msg#3 = hello::msg [phi:hello->print#0] -- pbuz1=pbuc1 
  lda #<msg
  sta.z print.msg
  lda #>msg
  sta.z print.msg+1
  jsr print
  // hello::@return
  // [10] return 
  rts
.segment Data
  msg: .text "hello "
  .byte 0
}

    // code segment
.segment Code
  // world
// void world()
world: {

    // constants

    // variables

    // [6] call print
  // [16] phi from world to print [phi:world->print]
  // [16] phi print::msg#3 = world::msg [phi:world->print#0] -- pbuz1=pbuc1 
  lda #<msg
  sta.z print.msg
  lda #>msg
  sta.z print.msg+1
  jsr print
  // world::@return
  // [7] return 
  rts
.segment Data
  msg: .text "world "
  .byte 0
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [12] call do10
  // [23] phi from main to do10 [phi:main->do10]
  // [23] phi do10::fn#3 = &hello [phi:main->do10#0] -- pprz1=pprc1 
  lda #<hello
  sta.z do10.fn
  lda #>hello
  sta.z do10.fn+1
  jsr do10
  // [13] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [14] call do10
  // [23] phi from main::@1 to do10 [phi:main::@1->do10]
  // [23] phi do10::fn#3 = &world [phi:main::@1->do10#0] -- pprz1=pprc1 
  lda #<world
  sta.z do10.fn
  lda #>world
  sta.z do10.fn+1
  jsr do10
  // main::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(4) char *msg)
print: {

    // constants

    // variables

  .label msg = 4
    // [17] phi from print to print::@1 [phi:print->print::@1]
  // [17] phi print::i#2 = 0 [phi:print->print::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [17] phi from print::@1 to print::@1 [phi:print::@1->print::@1]
  // [17] phi print::i#2 = print::i#1 [phi:print::@1->print::@1#0] -- register_copy 
  // print::@1
__b1:
  // [18] SCREEN[idx] = print::msg#3[print::i#2] -- pbuc1_derefidx_vbuz1=pbuz2_derefidx_vbuyy 
  lda (msg),y
  ldx.z idx
  sta SCREEN,x
  // [19] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [20] print::i#1 = ++ print::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [21] if(0!=print::msg#3[print::i#1]) goto print::@1 -- 0_neq_pbuz1_derefidx_vbuyy_then_la1 
  lda (msg),y
  cmp #0
  bne __b1
  // print::@return
  // [22] return 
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
  // [11] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

