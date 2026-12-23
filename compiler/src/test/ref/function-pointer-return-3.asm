  // Commodore 64 PRG executable file
.file [name="function-pointer-return-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Calling a function pointer with return value
// Calling a function pointer inside a struct without *
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_TASK = 3
  .label OFFSET_STRUCT_TASK_HANDLER = 1
  .label STACK_BASE = $103
  .label BORDER = $d020
  .label BACKGROUND = $d021

    // variables

    // code segment
.segment Code
  // set_border
// void set_border(__register(A) char col)
set_border: {

    // constants
  .const OFFSET_STACK_COL = 0

    // variables

    // [11] set_border::col#0 = stackidx(char,set_border::OFFSET_STACK_COL) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_COL,x
  // [12] *BORDER = set_border::col#0 -- _deref_pbuc1=vbuaa 
  sta BORDER
  // set_border::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // set_bg
// void set_bg(__register(A) char col)
set_bg: {

    // constants
  .const OFFSET_STACK_COL = 0

    // variables

    // [8] set_bg::col#0 = stackidx(char,set_bg::OFFSET_STACK_COL) -- vbuaa=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_COL,x
  // [9] *BACKGROUND = set_bg::col#0 -- _deref_pbuc1=vbuaa 
  sta BACKGROUND
  // set_bg::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // run
// void run(__zp(2) struct Task *task)
run: {

    // constants

    // variables

  .label task = 2
    // [14] stackpush(char) = ((char *)tasks)[main::$5] -- _stackpushbyte_=pbuc1_derefidx_vbuxx 
  lda tasks,x
  pha
  // [15] callexecute *(((void (**)(char))run::task#0)[OFFSET_STRUCT_TASK_HANDLER])  -- call__deref_(qprz1_derefidx_vbuc1) 
  ldy #OFFSET_STRUCT_TASK_HANDLER
  lda (task),y
  sta !+ +1
  iny
  lda (task),y
  sta !+ +2
!:
  jsr 0
  // sideeffect stackpullpadding(1) -- _stackpullpadding_1 
  pla
  // run::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label i = 4
    // [1] phi from main main::@1 to main::@1 [phi:main/main::@1->main::@1]
__b3:
  // [1] phi main::i#2 = 0 [phi:main/main::@1->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [2] if(main::i#2<4*SIZEOF_STRUCT_TASK/SIZEOF_STRUCT_TASK) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #4*SIZEOF_STRUCT_TASK/SIZEOF_STRUCT_TASK
  bcc __b2
  jmp __b3
  // main::@2
__b2:
  // [3] main::$6 = main::i#2 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z i
  asl
  // [4] main::$5 = main::$6 + main::i#2 -- vbuxx=vbuaa_plus_vbuz1 
  clc
  adc.z i
  tax
  // [5] run::task#0 = tasks + main::$5 -- pssz1=pssc1_plus_vbuxx 
  txa
  clc
  adc #<tasks
  sta.z run.task
  lda #>tasks
  adc #0
  sta.z run.task+1
  // [6] call run
  jsr run
  // main::@3
  // [7] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  tasks: .byte 0
  .word set_border
  .byte 0
  .word set_bg
  .byte 1
  .word set_border
  .byte 2
  .word set_bg

