  // Commodore 64 PRG executable file
.file [name="malloc-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Experiments with malloc() - a byte array
  // Global constants and variables

    // constants
  // Top of the heap used by malloc()
  .label HEAP_TOP = $a000
  .label BYTES = malloc.return

    // variables

    // code segment
.segment Code
  // malloc
// Allocates a block of size chars of memory, returning a pointer to the beginning of the block.
// The content of the newly allocated block of memory is not initialized, remaining with indeterminate values.
// void * malloc(unsigned int size)
malloc: {

    // constants
  .const size = $100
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

    // [9] phi from main to main::@1 [phi:main->main::@1]
  // [9] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [9] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [9] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [10] BYTES#0[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta BYTES,x
  // [11] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [12] if(main::i#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // main::@return
  // [13] return 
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

