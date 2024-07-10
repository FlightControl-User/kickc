  // Commodore 64 PRG executable file
.file [name="pointer-const-typedef.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test pointer to const and const pointer combined with typedef
  // Global constants and variables

    // constants
  // Const pointer
  .label cp0 = $400
  .label cp1 = $400
  .label cp2 = $400
  // Const pointer to const
  .label cpc0 = $400
  .label cpc1 = $400
  .label cpc2 = $400
  // Pointer to const
  .label pc0 = $400
  .label pc1 = $400
  .label pc2 = $400
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = *pc0 -- _deref_pbuc1=_deref_pbuc2 
  lda pc0
  sta SCREEN
  // [1] *(SCREEN+1) = *pc1 -- _deref_pbuc1=_deref_pbuc2 
  lda pc1
  sta SCREEN+1
  // [2] *(SCREEN+2) = *pc2 -- _deref_pbuc1=_deref_pbuc2 
  lda pc2
  sta SCREEN+2
  // [3] *(SCREEN+3) = *cp0 -- _deref_pbuc1=_deref_pbuc2 
  lda cp0
  sta SCREEN+3
  // [4] *(SCREEN+4) = *cp1 -- _deref_pbuc1=_deref_pbuc2 
  lda cp1
  sta SCREEN+4
  // [5] *(SCREEN+5) = *cp2 -- _deref_pbuc1=_deref_pbuc2 
  lda cp2
  sta SCREEN+5
  // [6] *(SCREEN+6) = *cpc0 -- _deref_pbuc1=_deref_pbuc2 
  lda cpc0
  sta SCREEN+6
  // [7] *(SCREEN+7) = *cpc1 -- _deref_pbuc1=_deref_pbuc2 
  lda cpc1
  sta SCREEN+7
  // [8] *(SCREEN+8) = *cpc2 -- _deref_pbuc1=_deref_pbuc2 
  lda cpc2
  sta SCREEN+8
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

