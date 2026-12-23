  // Commodore 64 PRG executable file
.file [name="liverange-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test effective live range and register allocation
// out::c should be a hardware register, main::i should be a hardware register, global idx should be a hardware register
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi idx#13 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi idx#13 = idx#10 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] out::c#0 = msg[main::i#2] -- vbuaa=pbuc1_derefidx_vbuyy 
  lda msg,y
  // [3] call out
  jsr out
  // main::@2
  // [4] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] if(main::i#1!=$c) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$c
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // out
// void out(__register(A) char c)
out: {

    // constants

    // variables

    // [7] SCREEN[idx#13] = out::c#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [8] idx#10 = ++ idx#13 -- vbuxx=_inc_vbuxx 
  inx
  // out::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  msg: .text "hello world!"
  .byte 0

