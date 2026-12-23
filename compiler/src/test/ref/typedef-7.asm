  // Commodore 64 PRG executable file
.file [name="typedef-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Typedef pointer to const/volatile type and instantiate it to const variable
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label cp = $a003
  .label vp = $a004

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *SCREEN = *cp -- _deref_pbuc1=_deref_pbuc2 
  lda cp
  sta SCREEN
  // [1] *(SCREEN+1) = *vp -- _deref_pbuc1=_deref_pbuc2 
  lda vp
  sta SCREEN+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

