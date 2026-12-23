  // Commodore 64 PRG executable file
.file [name="inline-asm-optimized.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests that inline assembler is optimized
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN
  // asm { lda#0 staSCREEN+1 lda#0 staSCREEN+2  }
  sta SCREEN+1
  sta SCREEN+2
  // [2] *(SCREEN+3) = 0 -- _deref_pbuc1=vbuc2 
  sta SCREEN+3
  // asm { lda#0 staSCREEN+4  }
  sta SCREEN+4
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

