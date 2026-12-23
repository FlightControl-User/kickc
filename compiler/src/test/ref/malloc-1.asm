  // Commodore 64 PRG executable file
.file [name="malloc-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Experiments with malloc() - a word array
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2
  // Top of the heap used by malloc()
  .label HEAP_TOP = $a000
  .label WORDS = malloc.return

    // variables

    // code segment
.segment Code
  // malloc
// Allocates a block of size chars of memory, returning a pointer to the beginning of the block.
// The content of the newly allocated block of memory is not initialized, remaining with indeterminate values.
// void * malloc(unsigned int size)
malloc: {

    // constants
  .const size = $200
  .label mem = HEAP_TOP-size
  .label return = mem

    // variables

    // malloc::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label w = 2
    // [9] phi from main to main::@1 [phi:main->main::@1]
  // [9] phi main::w#2 = WORDS#0 [phi:main->main::@1#0] -- pwuz1=pwuc1 
  lda #<WORDS
  sta.z w
  lda #>WORDS
  sta.z w+1
  // [9] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [9] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [9] phi main::w#2 = main::w#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [9] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [10] *main::w#2 = main::i#2 -- _deref_pwuz1=vbuxx 
  txa
  ldy #0
  sta (w),y
  tya
  iny
  sta (w),y
  // [11] main::w#1 = main::w#2 + SIZEOF_UNSIGNED_INT -- pwuz1=pwuz1_plus_vbuc1 
  lda #SIZEOF_UNSIGNED_INT
  clc
  adc.z w
  sta.z w
  bcc !+
  inc.z w+1
!:
  // [12] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [13] if(main::i#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] call malloc
  // [6] phi from __start::__init1 to malloc [phi:__start::__init1->malloc]
  jsr malloc
  // [3] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [4] call main
  // [8] phi from __start::@1 to main [phi:__start::@1->main]
  jsr main
  // __start::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

