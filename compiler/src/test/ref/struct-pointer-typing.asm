  // Commodore 64 PRG executable file
.file [name="struct-pointer-typing.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_BLOCK = 6
  .label OFFSET_STRUCT_BLOCK_PREV = 4
  .label OFFSET_STRUCT_BLOCK_NEXT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label ptr = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::ptr#2 = blocks [phi:main->main::@1#0] -- pssz1=pssc1 
  lda #<blocks
  sta.z ptr
  lda #>blocks
  sta.z ptr+1
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] ((unsigned int *)(struct Block *)((unsigned int *)main::ptr#2)[OFFSET_STRUCT_BLOCK_PREV])[OFFSET_STRUCT_BLOCK_NEXT] = ((unsigned int *)main::ptr#2)[OFFSET_STRUCT_BLOCK_NEXT] -- (qwuz1_derefidx_vbuc1)_derefidx_vbuc2=pwuz1_derefidx_vbuc2 
  ldy #OFFSET_STRUCT_BLOCK_PREV
  lda (ptr),y
  sta.z $fe
  iny
  lda (ptr),y
  sta.z $ff
  ldy #OFFSET_STRUCT_BLOCK_NEXT
  lda (ptr),y
  sta ($fe),y
  iny
  lda (ptr),y
  sta ($fe),y
  // [5] main::ptr#1 = main::ptr#2 + SIZEOF_STRUCT_BLOCK -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_BLOCK
  clc
  adc.z ptr
  sta.z ptr
  bcc !+
  inc.z ptr+1
!:
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::ptr#2 = main::ptr#1 [phi:main::@2->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  blocks: .fill 6*$a, 0

