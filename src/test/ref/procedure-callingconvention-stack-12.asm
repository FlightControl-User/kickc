  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-12.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// Test that comments are handled correctly
  // Global constants and variables

    // constants
  .label STACK_BASE = $103
  .label SCREEN = $400

    // variables

  .label idx = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [18] stackpush(char *) = main::str -- _stackpushptr_=pbuc1 
  // Print "hello"
  lda #>str
  pha
  lda #<str
  pha
  // [19] stackpush(char) = 1 -- _stackpushbyte_=vbuc1 
  lda #1
  pha
  // [20] callexecute print  -- call_vprc1 
  jsr print
  // sideeffect stackpullpadding(3) -- _stackpullpadding_3 
  tsx
  txa
  axs #-3
  txs
  // [22] stackpush(char *) = main::str1 -- _stackpushptr_=pbuc1 
  // Print "world"
  lda #>str1
  pha
  lda #<str1
  pha
  // [23] stackpush(char) = 2 -- _stackpushbyte_=vbuc1 
  lda #2
  pha
  // [24] callexecute print  -- call_vprc1 
  jsr print
  // sideeffect stackpullpadding(3) -- _stackpullpadding_3 
  tsx
  txa
  axs #-3
  txs
  // main::@return
  // [26] return 
  rts
.segment Data
  str: .text "hello"
  .byte 0
.segment Data
  str1: .text "world"
  .byte 0
}

    // code segment
.segment Code
  // print
// void print(__zp(2) char *str, __zp(5) char spacing)
print: {

    // constants
  .const OFFSET_STACK_STR = 1
  .const OFFSET_STACK_SPACING = 0

    // variables

  .label spacing = 3
  .label str = 4
    // [5] print::str#0 = stackidx(char *,print::OFFSET_STACK_STR) -- pbuz1=_stackidxptr_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_STR,x
  sta.z str
  lda STACK_BASE+OFFSET_STACK_STR+1,x
  sta.z str+1
  // [6] print::spacing#0 = stackidx(char,print::OFFSET_STACK_SPACING) -- vbuz1=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_SPACING,x
  sta.z spacing
  // [7] phi from print print::@3 to print::@1 [phi:print/print::@3->print::@1]
  // [7] phi print::str#2 = print::str#0 [phi:print/print::@3->print::@1#0] -- register_copy 
  // print::@1
__b1:
  // [8] if(0!=*print::str#2) goto print::@2 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (str),y
  cmp #0
  bne __b2
  // print::@return
  // [9] return 
  rts
  // print::@2
__b2:
  // [10] SCREEN[idx] = *print::str#2 -- pbuc1_derefidx_vbuz1=_deref_pbuz2 
  ldy #0
  lda (str),y
  ldy.z idx
  sta SCREEN,y
  // [11] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [12] print::str#1 = ++ print::str#2 -- pbuz1=_inc_pbuz1 
  inc.z str
  bne !+
  inc.z str+1
!:
  // [13] phi from print::@2 to print::@3 [phi:print::@2->print::@3]
  // [13] phi print::c#2 = 0 [phi:print::@2->print::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // print::@3
__b3:
  // [14] if(print::c#2<print::spacing#0) goto print::@4 -- vbuxx_lt_vbuz1_then_la1 
  cpx.z spacing
  bcc __b4
  jmp __b1
  // print::@4
__b4:
  // [15] SCREEN[idx] = ' ' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #' '
  ldy.z idx
  sta SCREEN,y
  // [16] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [17] print::c#1 = ++ print::c#2 -- vbuxx=_inc_vbuxx 
  inx
  // [13] phi from print::@4 to print::@3 [phi:print::@4->print::@3]
  // [13] phi print::c#2 = print::c#1 [phi:print::@4->print::@3#0] -- register_copy 
  jmp __b3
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
  // [3] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

