  // Commodore 64 PRG executable file
.file [name="stack-relative-addressing.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test stack-relative addressing (for passing parameters through the stack)
  // Global constants and variables

    // constants
  /** The hardware stack. The offset 3 is to skip the return address and the fact that the pointer is to the next free position. */
  .label STACK = $103
  /** The screen. */
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { lda#'1' pha lda#'2' pha lda#'3' pha  }
  // Push a few values to the stack
  lda #'1'
  pha
  lda #'2'
  pha
  lda #'3'
  pha
  // [1] call peek_stack
  // Then call a function
  jsr peek_stack
  // main::@1
  // asm { pla pla pla  }
  // Clean up the stack
  pla
  pla
  pla
  // main::@return
  // [3] return 
  rts
}

    // code segment
.segment Code
  // peek_stack
// Peek values from the stack using stack-relative addressing
// void peek_stack()
peek_stack: {

    // constants

    // variables

    // asm { tsx ldaSTACK,x staSCREEN ldaSTACK+1,x staSCREEN+1 ldaSTACK+2,x staSCREEN+2  }
  tsx
  lda STACK,x
  sta SCREEN
  lda STACK+1,x
  sta SCREEN+1
  lda STACK+2,x
  sta SCREEN+2
  // peek_stack::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

