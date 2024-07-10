  // Commodore 64 PRG executable file
.file [name="arrays-init-kasm-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test initializing array using KickAssembler
// Place array at hardcoded address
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

    // [0] *SCREEN = *SINTAB -- _deref_pbuc1=_deref_pbuc2 
  lda SINTAB
  sta SCREEN
  // main::@return
  // [1] return 
  rts
}

  // File Data Internal or Ignore
.segment Data
.pc = $1000 "SINTAB"
// Sine table at an absolute address in memory
SINTAB:
.fill 256, 128 + 128*sin(i*2*PI/256)


