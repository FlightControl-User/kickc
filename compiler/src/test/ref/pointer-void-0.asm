  // Commodore 64 PRG executable file
.file [name="pointer-void-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test simple void pointer (conversion without casting)
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400
  .label wp = w
  .label vp = wp
  .label bp = vp

    // variables

  .label w = 2
    // [0] main::w = $4d2 -- vwuz1=vwuc1 
  lda #<$4d2
  sta.z w
  lda #>$4d2
  sta.z w+1
  // [1] *main::SCREEN = *main::bp#0 -- _deref_pbuc1=_deref_pbuc2 
  lda.z bp
  sta SCREEN
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

