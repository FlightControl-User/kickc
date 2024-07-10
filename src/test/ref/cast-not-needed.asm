  // Commodore 64 PRG executable file
.file [name="cast-not-needed.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests a cast that is not needed
  // Global constants and variables

    // constants
  .label sprite = $5000
  .label SCREEN = $4400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label sprite_ptr = SCREEN+$378

    // variables

    // [0] *main::sprite_ptr#0 = (char)sprite/$40 -- _deref_pbuc1=vbuc2 
  lda #$ff&sprite/$40
  sta sprite_ptr
  // main::@return
  // [1] return 
  rts
}

    // File Data Internal or Ignore

