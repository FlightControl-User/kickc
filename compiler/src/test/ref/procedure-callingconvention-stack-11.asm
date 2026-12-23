  // Commodore 64 PRG executable file
.file [name="procedure-callingconvention-stack-11.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test a procedure with calling convention stack
// Returning and passing struct of struct  values
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label OFFSET_STRUCT_VECTOR_P2 = 2
  .label SIZEOF_STRUCT_VECTOR = 4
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

  .label i = $11
  .label v = $d
    // [29] phi from main to main::@1 [phi:main->main::@1]
  // [29] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [30] if(main::i#2<5) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #5
  bcc __b2
  // main::@return
  // [31] return 
  rts
  // main::@2
__b2:
  // sideeffect stackpushpadding(3) -- _stackpushpadding_3 
  pha
  pha
  pha
  // [33] stackpush(char) = main::i#2 -- _stackpushbyte_=vbuz1 
  lda.z i
  pha
  // [34] callexecute get  -- call_vprc1 
  jsr get
  // [35] main::v = stackpull(struct Vector) -- vssz1=_stackpullstruct_4_ 
  pla
  sta.z v
  pla
  sta.z v+1
  pla
  sta.z v+2
  pla
  sta.z v+3
  // [36] stackpush(struct Vector) = main::v -- _stackpushstruct_4_=vssz1 
  pha
  lda.z v+2
  pha
  lda.z v+1
  pha
  lda.z v
  pha
  // [37] callexecute print  -- call_vprc1 
  jsr print
  // sideeffect stackpullpadding(4) -- _stackpullpadding_4 
  tsx
  txa
  axs #-4
  txs
  // [39] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [29] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [29] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // get
// __zp($a) struct Vector get(__register(Y) char i)
get: {

    // constants
  .const OFFSET_STACK_I = 0
  .const OFFSET_STACK_RETURN_0 = 0

    // variables

  .label get__0 = 3
  .label get__2 = 4
  .label return = 5
  .label v = 9
    // [17] get::i#0 = stackidx(char,get::OFFSET_STACK_I) -- vbuyy=_stackidxbyte_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_I,x
  tay
  // [18] get::$0 = get::i#0 >> 1 -- vbuz1=vbuyy_ror_1 
  tya
  lsr
  sta.z get__0
  // [19] get::$1 = get::i#0 + 1 -- vbuxx=vbuyy_plus_1 
  tya
  tax
  inx
  // [20] get::$2 = get::i#0 << 1 -- vbuz1=vbuyy_rol_1 
  tya
  asl
  sta.z get__2
  // [21] *((char *)(struct Point *)&get::v) = get::i#0 -- _deref_pbuc1=vbuyy 
  sty.z v
  // [22] *((char *)(struct Point *)&get::v+OFFSET_STRUCT_POINT_Y) = get::$0 -- _deref_pbuc1=vbuz1 
  lda.z get__0
  sta.z v+OFFSET_STRUCT_POINT_Y
  // [23] *((char *)(struct Point *)&get::v+OFFSET_STRUCT_VECTOR_P2) = get::$1 -- _deref_pbuc1=vbuxx 
  stx.z v+OFFSET_STRUCT_VECTOR_P2
  // [24] *((char *)(struct Point *)&get::v+OFFSET_STRUCT_VECTOR_P2+OFFSET_STRUCT_POINT_Y) = get::$2 -- _deref_pbuc1=vbuz1 
  lda.z get__2
  sta.z v+OFFSET_STRUCT_VECTOR_P2+OFFSET_STRUCT_POINT_Y
  // [25] *(&get::return) = memcpy(*(&get::v), struct Vector, SIZEOF_STRUCT_VECTOR) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_VECTOR
!:
  lda v-1,y
  sta return-1,y
  dey
  bne !-
  // get::@return
  // [26] stackidx(struct Vector,get::OFFSET_STACK_RETURN_0) = get::return -- _stackidxstruct_4_vbuc1=vssz1 
  tsx
  lda.z return
  sta STACK_BASE+OFFSET_STACK_RETURN_0,x
  lda.z return+1
  sta STACK_BASE+OFFSET_STACK_RETURN_0+1,x
  lda.z return+2
  sta STACK_BASE+OFFSET_STACK_RETURN_0+2,x
  lda.z return+3
  sta STACK_BASE+OFFSET_STACK_RETURN_0+3,x
  // [27] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(5) struct Vector v)
print: {

    // constants
  .const OFFSET_STACK_V = 0

    // variables

  .label v = $d
    // [5] print::v = stackidx(struct Vector,print::OFFSET_STACK_V) -- vssz1=_stackidxstruct_4_vbuc1 
  tsx
  lda STACK_BASE+OFFSET_STACK_V,x
  sta.z v
  lda STACK_BASE+OFFSET_STACK_V+1,x
  sta.z v+1
  lda STACK_BASE+OFFSET_STACK_V+2,x
  sta.z v+2
  lda STACK_BASE+OFFSET_STACK_V+3,x
  sta.z v+3
  // [6] SCREEN[idx] = *((char *)(struct Point *)&print::v) -- pbuc1_derefidx_vbuz1=_deref_pbuc2 
  lda.z v
  ldy.z idx
  sta SCREEN,y
  // [7] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [8] SCREEN[idx] = *((char *)(struct Point *)&print::v+OFFSET_STRUCT_POINT_Y) -- pbuc1_derefidx_vbuz1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_POINT_Y
  ldy.z idx
  sta SCREEN,y
  // [9] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [10] SCREEN[idx] = *((char *)(struct Point *)&print::v+OFFSET_STRUCT_VECTOR_P2) -- pbuc1_derefidx_vbuz1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_VECTOR_P2
  ldy.z idx
  sta SCREEN,y
  // [11] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [12] SCREEN[idx] = *((char *)(struct Point *)&print::v+OFFSET_STRUCT_VECTOR_P2+OFFSET_STRUCT_POINT_Y) -- pbuc1_derefidx_vbuz1=_deref_pbuc2 
  lda.z v+OFFSET_STRUCT_VECTOR_P2+OFFSET_STRUCT_POINT_Y
  ldy.z idx
  sta SCREEN,y
  // [13] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // [14] SCREEN[idx] = ' ' -- pbuc1_derefidx_vbuz1=vbuc2 
  lda #' '
  ldy.z idx
  sta SCREEN,y
  // [15] idx = ++ idx -- vbuz1=_inc_vbuz1 
  inc.z idx
  // print::@return
  // [16] return 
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

