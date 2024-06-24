  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// Returning and passing struct values
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SIZEOF_STRUCT_POINT = 2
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

  .label p = 7
  .label i = 9
    // [19] phi from main to main::@1 [phi:main->main::@1]
  // [19] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [20] if(main::i#2<5) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #5
  bcc __b2
  // main::@return
  // [21] return 
  rts
  // main::@2
__b2:
  // sideeffect stackpushpadding(1) -- _stackpushpadding_1 
  pha
  // [23] stackpush(char) = main::i#2 -- _stackpushbyte_=vbuz1 
  lda.z i
  pha
  // [24] callexecute get  -- call_vprc1 
  jsr get
  // [25] main::p = stackpull(struct Point) -- vssz1=_stackpullstruct_2_ 
  pla
  sta.z p
  pla
  sta.z p+1
  // [26] stackpush(struct Point) = main::p -- _stackpushstruct_2_=vssz1 
  pha
  lda.z p
  pha
  // [27] callexecute print  -- call_vprc1 
  jsr print
  // sideeffect stackpullpadding(2) -- _stackpullpadding_2 
  pla
  pla
  // [29] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [19] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [19] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // get
// __zp(6) struct Point get(__register(X) char i)
get: {

    // constants
  .const OFFSET_STACK_I = 0
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

  .label p = 3
  .label return = 5
    // [11] get::i#0 = stackidx(char,get::OFFSET_STACK_I) -- vbuxx=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_I,x
  tax
  // [12] get::$0 = get::i#0 >> 1 -- vbuaa=vbuxx_ror_1 
  txa
  lsr
  // [13] *((char *)&get::p) = get::i#0 -- _deref_pbuc1=vbuxx 
  stx.z p
  // [14] *((char *)&get::p+OFFSET_STRUCT_POINT_Y) = get::$0 -- _deref_pbuc1=vbuaa 
  sta.z p+OFFSET_STRUCT_POINT_Y
  // [15] *(&get::return) = memcpy(*(&get::p), struct Point, SIZEOF_STRUCT_POINT) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_POINT
!:
  lda p-1,y
  sta return-1,y
  dey
  bne !-
  // get::@return
  // [16] stackidx(struct Point,get::OFFSET_STACK_RETURN_0) = get::return -- _stackidxstruct_2_vbuc1=vssz1 
  tsx
  lda.z return
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  lda.z return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_0+1,x
  // [17] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) struct Point p)
print: {

    // constants
  .const OFFSET_STACK_P = 0

    // variables

  .label p = 7
    // [5] print::p = stackidx(struct Point,print::OFFSET_STACK_P) -- vssz1=_stackidxstruct_2_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_P,x
  sta.z p
  lda STACK_BASE+OFFSET_STACK_P+1,x
  sta.z p+1
  // [6] SCREEN[idx] = *((char *)&print::p) -- pbuc1_derefidx_vbuz1=_deref_pbuc2 
  lda.z p
  ldy.z idx
  sta SCREEN,y
  // [7] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [8] SCREEN[idx] = *((char *)&print::p+OFFSET_STRUCT_POINT_Y) -- pbuc1_derefidx_vbuz1=_deref_pbuc2 
  lda.z p+OFFSET_STRUCT_POINT_Y
  ldy.z idx
  sta SCREEN,y
  // [9] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // print::@return
  // [10] return 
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
  // [3] callexecute main  -- call_vprc1 
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

