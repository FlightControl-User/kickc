  // Commodore 64 PRG executable file
.file [name="encoding-literal-char.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests encoding of literal chars
  // Global constants and variables

    // constants
.encoding "petscii_mixed"
  .label cpm = 'A'
.encoding "petscii_upper"
  .label ccpu = 'A'
.encoding "screencode_mixed"
  .label csm = 'A'
.encoding "screencode_upper"
  .label csu = 'A'
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *screen = cpm -- _deref_pbuc1=vbuc2 
  lda #cpm
  sta screen
  // [1] *(screen+1) = ccpu -- _deref_pbuc1=vbuc2 
  lda #ccpu
  sta screen+1
  // [2] *(screen+2) = csm -- _deref_pbuc1=vbuc2 
  lda #csm
  sta screen+2
  // [3] *(screen+3) = csu -- _deref_pbuc1=vbuc2 
  lda #csu
  sta screen+3
  // [4] *(screen+$28) = *spm -- _deref_pbuc1=_deref_pbuc2 
  lda spm
  sta screen+$28
  // [5] *(screen+$29) = *spu -- _deref_pbuc1=_deref_pbuc2 
  lda spu
  sta screen+$29
  // [6] *(screen+$2a) = *ssm -- _deref_pbuc1=_deref_pbuc2 
  lda ssm
  sta screen+$2a
  // [7] *(screen+$2b) = *ssu -- _deref_pbuc1=_deref_pbuc2 
  lda ssu
  sta screen+$2b
  // main::@return
  // [8] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
.encoding "petscii_mixed"
  spm: .text "A"
  .byte 0
.segment Data
.encoding "petscii_upper"
  spu: .text "A"
  .byte 0
.segment Data
.encoding "screencode_mixed"
  ssm: .text "A"
  .byte 0
.segment Data
.encoding "screencode_upper"
  ssu: .text "A"
  .byte 0

