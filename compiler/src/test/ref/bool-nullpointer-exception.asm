  // Commodore 64 PRG executable file
.file [name="bool-nullpointer-exception.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Some bool code that causes a NullPointerException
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi framedone#1 = true [phi:main->main::@1#0] -- vboaa=vboc1 
  lda #1
  jmp __b2
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
__b1:
  // [1] phi framedone#1 = false [phi:main::@2->main::@1#0] -- vboaa=vboc1 
  lda #0
  // main::@1
  // main::@2
__b2:
  // [2] if(framedone#1) goto main::@1 -- vboaa_then_la1 
  cmp #0
  bne __b1
  jmp __b2
}

    // File Data Internal or Ignore

