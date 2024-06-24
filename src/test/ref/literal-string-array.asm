  // Commodore 64 PRG executable file
.file [name="literal-string-array.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests literal string array
  // Global constants and variables

    // constants
  .label SIZEOF_POINTER = 2
  .label SCREEN = $400
  .label NUL = 0

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label msg = 2
  .label c = 4
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#4 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::msg#2 = msgs [phi:main->main::@1#1] -- qbuz1=qbuc1 
  lda #<msgs
  sta.z msg
  lda #>msgs
  sta.z msg+1
  // main::@1
__b1:
  // [2] if((char *)0!=*main::msg#2) goto main::@2 -- pbuc1_neq__deref_qbuz1_then_la1 
  ldy #0
  tya
  cmp (msg),y
  bne __b2
  iny
  cmp (msg),y
  bne __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::c#0 = *main::msg#2 -- pbuz1=_deref_qbuz2 
  ldy #0
  lda (msg),y
  sta.z c
  iny
  lda (msg),y
  sta.z c+1
  // [5] phi from main::@2 main::@4 to main::@3 [phi:main::@2/main::@4->main::@3]
  // [5] phi main::i#2 = main::i#4 [phi:main::@2/main::@4->main::@3#0] -- register_copy 
  // [5] phi main::c#2 = main::c#0 [phi:main::@2/main::@4->main::@3#1] -- register_copy 
  // main::@3
__b3:
  // [6] if(0!=*main::c#2) goto main::@4 -- 0_neq__deref_pbuz1_then_la1 
  ldy #0
  lda (c),y
  cmp #0
  bne __b4
  // main::@5
  // [7] main::msg#1 = main::msg#2 + SIZEOF_POINTER -- qbuz1=qbuz1_plus_vbuc1 
  lda #SIZEOF_POINTER
  clc
  adc.z msg
  sta.z msg
  bcc !+
  inc.z msg+1
!:
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::i#4 = main::i#2 [phi:main::@5->main::@1#0] -- register_copy 
  // [1] phi main::msg#2 = main::msg#1 [phi:main::@5->main::@1#1] -- register_copy 
  jmp __b1
  // main::@4
__b4:
  // [8] SCREEN[main::i#2] = *main::c#2 -- pbuc1_derefidx_vbuxx=_deref_pbuz1 
  ldy #0
  lda (c),y
  sta SCREEN,x
  // [9] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [10] main::c#1 = ++ main::c#2 -- pbuz1=_inc_pbuz1 
  inc.z c
  bne !+
  inc.z c+1
!:
  jmp __b3
}

    // File Data Internal or Ignore
.segment Data
  // Works
  // char*[] msgs = { (char*)"hello", (char*)"cruel", (char*)"world", (char*)NUL };
  // Not working
  msgs: .word __0, __1, __2, NUL
.segment Data
  __0: .text "hello"
  .byte 0
.segment Data
  __1: .text "cruel"
  .byte 0
.segment Data
  __2: .text "world"
  .byte 0

