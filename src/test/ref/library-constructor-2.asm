// Demonstrates Library Constructor Functionality
// Constructors are removed if not needed
  // Commodore 64 PRG executable file
.file [name="library-constructor-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
  .label SCREEN = $400
  .label my_value = 2
.segment Code
__start: {
    // volatile char my_value
    lda #0
    sta.z my_value
    jsr main
    rts
}
main: {
    // SCREEN[2] = '*'
    lda #'*'
    sta SCREEN+2
    // }
    rts
}
