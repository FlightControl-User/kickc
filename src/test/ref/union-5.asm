  // Commodore 64 PRG executable file
.file [name="union-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior - union initializer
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

    // [0] *SCREEN = *((char *)&ipv4+3) -- _deref_pbuc1=_deref_pbuc2 
  lda ipv4+3
  sta SCREEN
  // [1] *(SCREEN+1) = *((char *)&ipv4+2) -- _deref_pbuc1=_deref_pbuc2 
  lda ipv4+2
  sta SCREEN+1
  // [2] *(SCREEN+2) = *((char *)&ipv4+1) -- _deref_pbuc1=_deref_pbuc2 
  lda ipv4+1
  sta SCREEN+2
  // [3] *(SCREEN+3) = *((char *)&ipv4) -- _deref_pbuc1=_deref_pbuc2 
  lda ipv4
  sta SCREEN+3
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  ipv4: .dword $12345678

