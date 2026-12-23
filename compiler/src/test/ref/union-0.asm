  // Commodore 64 PRG executable file
.file [name="union-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior
  // Global constants and variables

    // constants
  .label SIZEOF_UNION_DATA = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *((unsigned int *)&data) = $4d2 -- _deref_pwuc1=vwuc2 
  lda #<$4d2
  sta data
  lda #>$4d2
  sta data+1
  // [1] *SCREEN = *((char *)&data) -- _deref_pbuc1=_deref_pbuc2 
  lda data
  sta SCREEN
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  data: .fill SIZEOF_UNION_DATA, 0

