  // Commodore 64 PRG executable file
.file [name="function-pointer-advanced-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Tests calling advanced functions pointers (with multiple parameters and a return value)
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  .label SIZEOF_CHAR = 1

    // variables

  .label idx = 2
  .label line = 3
    // code segment
.segment Code
  // sum
// __register(A) char sum(__zp($a) char a, __register(A) char b)
sum: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = $a
    // [24] sum::a#0 = stackidx(char,sum::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a
  // [25] sum::b#0 = stackidx(char,sum::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [26] sum::return#0 = sum::a#0 + sum::b#0 -- vbuaa=vbuz1_plus_vbuaa 
  clc
  adc.z a
  // sum::@return
  // [27] stackidx(char,sum::OFFSET_STACK_RETURN_1) = sum::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [28] return 
  rts
}

    // code segment
.segment Code
  // cout
// void cout(__register(X) char c)
cout: {

    // constants

    // variables

    // [85] line[idx#27] = cout::c#7 -- pbuz1_derefidx_vbuz2=vbuxx 
  ldy.z idx
  txa
  sta (line),y
  // [86] idx#0 = ++ idx#27 -- vbuz1=_inc_vbuz1 
  inc.z idx
  // cout::@return
  // [87] return 
  rts
}

    // code segment
.segment Code
  // ln
// void ln()
ln: {

    // constants

    // variables

    // [54] line = line + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // ln::@return
  // [55] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(3) char i)
print: {

    // constants

    // variables

  .label i = 5
    // [77] print::$0 = print::i#2 >> 4 -- vbuaa=vbuz1_ror_4 
  lda.z i
  lsr
  lsr
  lsr
  lsr
  // [78] cout::c#0 = HEX[print::$0] -- vbuxx=pbuc1_derefidx_vbuaa 
  tay
  ldx HEX,y
  // [79] call cout
  // [84] phi from print to cout [phi:print->cout]
  // [84] phi idx#27 = idx#53 [phi:print->cout#0] -- register_copy 
  // [84] phi cout::c#7 = cout::c#0 [phi:print->cout#1] -- register_copy 
  jsr cout
  // print::@1
  // [80] print::$2 = print::i#2 & $f -- vbuaa=vbuz1_band_vbuc1 
  lda #$f
  and.z i
  // [81] cout::c#1 = HEX[print::$2] -- vbuxx=pbuc1_derefidx_vbuaa 
  tay
  ldx HEX,y
  // [82] call cout
  // [84] phi from print::@1 to cout [phi:print::@1->cout]
  // [84] phi idx#27 = idx#0 [phi:print::@1->cout#0] -- register_copy 
  // [84] phi cout::c#7 = cout::c#1 [phi:print::@1->cout#1] -- register_copy 
  jsr cout
  // print::@return
  // [83] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 9
    // [30] phi from main to main::@1 [phi:main->main::@1]
  // [30] phi idx#54 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [30] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  sta.z i
  // main::@1
__b1:
  // [31] if(main::i#2<6*SIZEOF_CHAR) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #6*SIZEOF_CHAR
  bcc __b2
  // [32] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // main::@3
  // [33] call ln
  jsr ln
  // [34] phi from main::@3 to main::@6 [phi:main::@3->main::@6]
  // main::@6
  // [35] call exec
  // [56] phi from main::@6 to exec [phi:main::@6->exec]
  // [56] phi exec::collect#10 = &sum [phi:main::@6->exec#0] -- pprz1=pprc1 
  lda #<sum
  sta.z exec.collect
  lda #>sum
  sta.z exec.collect+1
  jsr exec
  // [36] phi from main::@6 to main::@7 [phi:main::@6->main::@7]
  // main::@7
  // [37] call ln
  jsr ln
  // [38] phi from main::@7 to main::@8 [phi:main::@7->main::@8]
  // main::@8
  // [39] call exec
  // [56] phi from main::@8 to exec [phi:main::@8->exec]
  // [56] phi exec::collect#10 = &min [phi:main::@8->exec#0] -- pprz1=pprc1 
  lda #<min
  sta.z exec.collect
  lda #>min
  sta.z exec.collect+1
  jsr exec
  // [40] phi from main::@8 to main::@9 [phi:main::@8->main::@9]
  // main::@9
  // [41] call ln
  jsr ln
  // [42] phi from main::@9 to main::@10 [phi:main::@9->main::@10]
  // main::@10
  // [43] call exec
  // [56] phi from main::@10 to exec [phi:main::@10->exec]
  // [56] phi exec::collect#10 = &max [phi:main::@10->exec#0] -- pprz1=pprc1 
  lda #<max
  sta.z exec.collect
  lda #>max
  sta.z exec.collect+1
  jsr exec
  // [44] phi from main::@10 to main::@11 [phi:main::@10->main::@11]
  // main::@11
  // [45] call ln
  jsr ln
  // [46] phi from main::@11 to main::@12 [phi:main::@11->main::@12]
  // main::@12
  // [47] call exec
  // [56] phi from main::@12 to exec [phi:main::@12->exec]
  // [56] phi exec::collect#10 = &xor [phi:main::@12->exec#0] -- pprz1=pprc1 
  lda #<xor
  sta.z exec.collect
  lda #>xor
  sta.z exec.collect+1
  jsr exec
  // main::@return
  // [48] return 
  rts
  // main::@2
__b2:
  // [49] print::i#0 = INPUT[main::i#2] -- vbuz1=pbuc1_derefidx_vbuz2 
  ldy.z i
  lda INPUT,y
  sta.z print.i
  // [50] call print
  // [76] phi from main::@2 to print [phi:main::@2->print]
  // [76] phi idx#53 = idx#54 [phi:main::@2->print#0] -- register_copy 
  // [76] phi print::i#2 = print::i#0 [phi:main::@2->print#1] -- register_copy 
  jsr print
  // [51] phi from main::@2 to main::@4 [phi:main::@2->main::@4]
  // main::@4
  // [52] call cout
  // [84] phi from main::@4 to cout [phi:main::@4->cout]
  // [84] phi idx#27 = idx#0 [phi:main::@4->cout#0] -- register_copy 
  // [84] phi cout::c#7 = ' ' [phi:main::@4->cout#1] -- vbuxx=vbuc1 
  ldx #' '
  jsr cout
  // main::@5
  // [53] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [30] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [30] phi idx#54 = idx#0 [phi:main::@5->main::@1#0] -- register_copy 
  // [30] phi main::i#2 = main::i#1 [phi:main::@5->main::@1#1] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // exec
// void exec(__zp($b) char (*collect)(char, char))
exec: {

    // constants

    // variables

  .label collect = 6
  .label i = 8
  .label out = 5
    // [57] call cout
  // [84] phi from exec to cout [phi:exec->cout]
  // [84] phi idx#27 = 0 [phi:exec->cout#0] -- vbuz1=vbuc1 
  lda #0
  sta.z idx
  // [84] phi cout::c#7 = ' ' [phi:exec->cout#1] -- vbuxx=vbuc1 
  ldx #' '
  jsr cout
  // [58] phi from exec to exec::@4 [phi:exec->exec::@4]
  // exec::@4
  // [59] call cout
  // [84] phi from exec::@4 to cout [phi:exec::@4->cout]
  // [84] phi idx#27 = idx#0 [phi:exec::@4->cout#0] -- register_copy 
  // [84] phi cout::c#7 = ' ' [phi:exec::@4->cout#1] -- vbuxx=vbuc1 
  ldx #' '
  jsr cout
  // [60] phi from exec::@4 to exec::@5 [phi:exec::@4->exec::@5]
  // exec::@5
  // [61] call cout
  // [84] phi from exec::@5 to cout [phi:exec::@5->cout]
  // [84] phi idx#27 = idx#0 [phi:exec::@5->cout#0] -- register_copy 
  // [84] phi cout::c#7 = ' ' [phi:exec::@5->cout#1] -- vbuxx=vbuc1 
  ldx #' '
  jsr cout
  // exec::@6
  // [62] exec::out#0 = *INPUT -- vbuz1=_deref_pbuc1 
  lda INPUT
  sta.z out
  // [63] phi from exec::@6 to exec::@1 [phi:exec::@6->exec::@1]
  // [63] phi exec::out#2 = exec::out#0 [phi:exec::@6->exec::@1#0] -- register_copy 
  // [63] phi exec::i#2 = 1 [phi:exec::@6->exec::@1#1] -- vbuz1=vbuc1 
  lda #1
  sta.z i
  // exec::@1
__b1:
  // [64] if(exec::i#2<6*SIZEOF_CHAR) goto exec::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #6*SIZEOF_CHAR
  bcc __b2
  // exec::@return
  // [65] return 
  rts
  // exec::@2
__b2:
  // [66] stackpush(char) = exec::out#2 -- _stackpushbyte_=vbuz1 
  lda.z out
  pha
  // [67] stackpush(char) = INPUT[exec::i#2] -- _stackpushbyte_=pbuc1_derefidx_vbuz1 
  ldy.z i
  lda INPUT,y
  pha
  // [68] callexecute *exec::collect#10  -- call__deref_pprz1 
  jsr icall1
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // [70] exec::out#1 = stackpull(char) -- vbuz1=_stackpullbyte_ 
  pla
  sta.z out
  // exec::@3
  // [71] print::i#1 = exec::out#1
  // [72] call print
  // [76] phi from exec::@3 to print [phi:exec::@3->print]
  // [76] phi idx#53 = idx#0 [phi:exec::@3->print#0] -- register_copy 
  // [76] phi print::i#2 = print::i#1 [phi:exec::@3->print#1] -- register_copy 
  jsr print
  // [73] phi from exec::@3 to exec::@7 [phi:exec::@3->exec::@7]
  // exec::@7
  // [74] call cout
  // [84] phi from exec::@7 to cout [phi:exec::@7->cout]
  // [84] phi idx#27 = idx#0 [phi:exec::@7->cout#0] -- register_copy 
  // [84] phi cout::c#7 = ' ' [phi:exec::@7->cout#1] -- vbuxx=vbuc1 
  ldx #' '
  jsr cout
  // exec::@8
  // [75] exec::i#1 = ++ exec::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [63] phi from exec::@8 to exec::@1 [phi:exec::@8->exec::@1]
  // [63] phi exec::out#2 = exec::out#1 [phi:exec::@8->exec::@1#0] -- register_copy 
  // [63] phi exec::i#2 = exec::i#1 [phi:exec::@8->exec::@1#1] -- register_copy 
  jmp __b1
icall1:
  jmp (collect)
}

    // code segment
.segment Code
  // max
// __register(A) char max(__zp(9) char a, __register(A) char b)
max: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = 9
    // [17] max::a#0 = stackidx(char,max::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a
  // [18] max::b#0 = stackidx(char,max::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [19] if(max::a#0>max::b#0) goto max::@1 -- vbuz1_gt_vbuaa_then_la1 
  cmp.z a
  bcc __b1
  // [21] phi from max max::@1 to max::@return [phi:max/max::@1->max::@return]
  // [21] phi max::return#2 = max::b#0 [phi:max/max::@1->max::@return#0] -- register_copy 
  jmp __breturn
  // max::@1
__b1:
  // [20] max::return#4 = max::a#0 -- vbuaa=vbuz1 
  lda.z a
  // max::@return
__breturn:
  // [22] stackidx(char,max::OFFSET_STACK_RETURN_1) = max::return#2 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [23] return 
  rts
}

    // code segment
.segment Code
  // min
// __register(A) char min(__register(Y) char a, __register(A) char b)
min: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

    // [10] min::a#0 = stackidx(char,min::OFFSET_STACK_A) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  tay
  // [11] min::b#0 = stackidx(char,min::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [12] if(min::a#0<min::b#0) goto min::@1 -- vbuyy_lt_vbuaa_then_la1 
  sta.z $ff
  cpy.z $ff
  bcc __b1
  // [14] phi from min min::@1 to min::@return [phi:min/min::@1->min::@return]
  // [14] phi min::return#2 = min::b#0 [phi:min/min::@1->min::@return#0] -- register_copy 
  jmp __breturn
  // min::@1
__b1:
  // [13] min::return#4 = min::a#0 -- vbuaa=vbuyy 
  tya
  // min::@return
__breturn:
  // [15] stackidx(char,min::OFFSET_STACK_RETURN_1) = min::return#2 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [16] return 
  rts
}

    // code segment
.segment Code
  // xor
// __register(A) char xor(__zp(8) char a, __register(A) char b)
xor: {

    // constants
  .const OFFSET_STACK_A = 1
  .const OFFSET_STACK_B = 0
  .const OFFSET_STACK_RETURN_1 = 1

    // variables

  .label a = 8
    // [5] xor::a#0 = stackidx(char,xor::OFFSET_STACK_A) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_A,x
  sta.z a
  // [6] xor::b#0 = stackidx(char,xor::OFFSET_STACK_B) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_B,x
  // [7] xor::return#0 = xor::a#0 ^ xor::b#0 -- vbuaa=vbuz1_bxor_vbuaa 
  eor.z a
  // xor::@return
  // [8] stackidx(char,xor::OFFSET_STACK_RETURN_1) = xor::return#0 -- _stackidxbyte_vbuc1=vbuaa 
  tsx
  sta STACK_BASE+OFFSET_STACK_RETURN_1,x
  // [9] return 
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
  // [1] line = (char *) 1024 -- pbuz1=pbuc1 
  lda #<$400
  sta.z line
  lda #>$400
  sta.z line+1
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  // [29] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  INPUT: .byte 2, 1, 3, 4, 6, 5
.segment Data
  HEX: .text "0123456789abcdef"
  .byte 0

