  // Commodore 64 PRG executable file
.file [name="memory-heap.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Experiments with malloc()
  // Global constants and variables

    // constants
  // Top of the heap used by malloc()
  .label HEAP_TOP = $a000

    // variables

  .label heap_head = 2
    // code segment
.segment Code
  // malloc
// Allocates a block of size chars of memory, returning a pointer to the beginning of the block.
// The content of the newly allocated block of memory is not initialized, remaining with indeterminate values.
// void * malloc(unsigned int size)
malloc: {

    // constants

    // variables

  .label mem = 4
    // [15] malloc::mem#0 = heap_head#8 - $64 -- pbuz1=pbuz2_minus_vbuc1 
  sec
  lda.z heap_head
  sbc #$64
  sta.z mem
  lda.z heap_head+1
  sbc #0
  sta.z mem+1
  // [16] heap_head#0 = malloc::mem#0 -- pbuz1=pbuz2 
  lda.z mem
  sta.z heap_head
  lda.z mem+1
  sta.z heap_head+1
  // malloc::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

  .label buf1 = 6
  .label buf2 = 4
    // [1] call malloc
  // [14] phi from main to malloc [phi:main->malloc]
  // [14] phi heap_head#8 = HEAP_TOP [phi:main->malloc#0] -- pbuz1=pbuc1 
  lda #<HEAP_TOP
  sta.z heap_head
  lda #>HEAP_TOP
  sta.z heap_head+1
  jsr malloc
  // main::@2
  // [2] main::buf1#0 = (char *)(void *)malloc::mem#0 -- pbuz1=pbuz2 
  lda.z malloc.mem
  sta.z buf1
  lda.z malloc.mem+1
  sta.z buf1+1
  // [3] call malloc
  // [14] phi from main::@2 to malloc [phi:main::@2->malloc]
  // [14] phi heap_head#8 = heap_head#0 [phi:main::@2->malloc#0] -- register_copy 
  jsr malloc
  // main::@3
  // [4] main::buf2#0 = (char *)(void *)malloc::mem#0
  // [5] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [5] phi main::i#2 = 0 [phi:main::@3->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [5] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [5] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [6] main::buf1#0[main::i#2] = main::i#2 -- pbuz1_derefidx_vbuyy=vbuyy 
  tya
  sta (buf1),y
  // [7] main::$4 = $ff - main::i#2 -- vbuaa=vbuc1_minus_vbuyy 
  tya
  eor #$ff
  sec
  adc #$ff
  // [8] main::buf2#0[main::i#2] = main::$4 -- pbuz1_derefidx_vbuyy=vbuaa 
  sta (buf2),y
  // [9] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [10] if(main::i#1!=$64) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$64
  bne __b1
  // main::@4
  // [11] *main::screen = *main::buf1#0 -- _deref_pbuc1=_deref_pbuz1 
  ldy #0
  lda (buf1),y
  sta screen
  // [12] *(main::screen+1) = *main::buf2#0 -- _deref_pbuc1=_deref_pbuz1 
  lda (buf2),y
  sta screen+1
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

