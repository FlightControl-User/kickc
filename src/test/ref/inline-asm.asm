  // Commodore 64 PRG executable file
.file [name="inline-asm.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // asm { lda#'a' ldx#$ff !: sta$0400,x sta$0500,x sta$0600,x sta$0700,x dex bne!-  }
  lda #'a'
  ldx #$ff
!:
  sta $400,x
  sta $500,x
  sta $600,x
  sta $700,x
  dex
  bne !-
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

