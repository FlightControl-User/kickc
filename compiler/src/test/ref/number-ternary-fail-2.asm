  // Commodore 64 PRG executable file
.file [name="number-ternary-fail-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Failing number type resolving in ternary operator
// Currently fails in the ternary operator with number-issues if integer literal is not specified!
  // Global constants and variables

    // constants
  // Top of the heap used by malloc()
  .label HEAP_TOP = $a000

    // variables

    // code segment
.segment Code
  // malloc
// Allocates a block of size chars of memory, returning a pointer to the beginning of the block.
// The content of the newly allocated block of memory is not initialized, remaining with indeterminate values.
// void * malloc(unsigned int size)
malloc: {

    // constants
  .const size = main.width*main.height
  .label mem = HEAP_TOP-size
  .label return = mem

    // variables

    // malloc::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // SolveMaze
// void SolveMaze(char *maze, unsigned int width, unsigned int height)
SolveMaze: {

    // constants
  .const x = 3
  .const y = 2

    // variables

  .label forward = 2
    // [9] phi from SolveMaze to SolveMaze::@1 [phi:SolveMaze->SolveMaze::@1]
  // [9] phi SolveMaze::forward#3 = 0 [phi:SolveMaze->SolveMaze::@1#0] -- vwuz1=vwuc1 
  lda #<0
  sta.z forward
  sta.z forward+1
  // SolveMaze::@1
  // SolveMaze::@2
__b2:
  // [10] if(0!=SolveMaze::forward#3) goto SolveMaze::@3 -- 0_neq_vwuz1_then_la1 
  lda.z forward
  ora.z forward+1
  bne __b3
  // [12] phi from SolveMaze::@2 to SolveMaze::@4 [phi:SolveMaze::@2->SolveMaze::@4]
  // [12] phi SolveMaze::$9 = 3 [phi:SolveMaze::@2->SolveMaze::@4#0] -- vbuaa=vbuc1 
  lda #3
  jmp __b4
  // [11] phi from SolveMaze::@2 to SolveMaze::@3 [phi:SolveMaze::@2->SolveMaze::@3]
  // SolveMaze::@3
__b3:
  // [12] phi from SolveMaze::@3 to SolveMaze::@4 [phi:SolveMaze::@3->SolveMaze::@4]
  // [12] phi SolveMaze::$9 = 2 [phi:SolveMaze::@3->SolveMaze::@4#0] -- vbuaa=vbuc1 
  lda #2
  // SolveMaze::@4
__b4:
  // [13] *(main::maze#1+SolveMaze::y*main::width+SolveMaze::x) = SolveMaze::$9 -- _deref_pbuc1=vbuaa 
  sta main.maze+y*main.width+x
  // [9] phi from SolveMaze::@4 to SolveMaze::@1 [phi:SolveMaze::@4->SolveMaze::@1]
  // [9] phi SolveMaze::forward#3 = 1 [phi:SolveMaze::@4->SolveMaze::@1#0] -- vwuz1=vbuc1 
  lda #<1
  sta.z forward
  lda #>1
  sta.z forward+1
  jmp __b2
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label width = $12*2+3
  .label height = 6*2+3
  .label maze = malloc.return

    // variables

    // [1] call malloc
  // [6] phi from main to malloc [phi:main->malloc]
  jsr malloc
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call SolveMaze
  // [8] phi from main::@1 to SolveMaze [phi:main::@1->SolveMaze]
  jsr SolveMaze
  // main::@2
  // asm { loop: jmploop  }
loop:
  jmp loop
  // main::@return
  // [5] return 
}

    // File Data Internal or Ignore

