/// @file
/// Functions for performing input and output.
  // Commodore 64 PRG executable file
.file [name="ducks-array.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
  // The random state variable
  .label rand_state = 3
.segment Code
__start: {
    // volatile unsigned int rand_state = 1
    lda #<1
    sta.z rand_state
    lda #>1
    sta.z rand_state+1
    jsr main
    rts
}
main: {
    // chrout(149)
    lda #$95
    sta.z chrout.petscii
    jsr chrout
    // chrout(points[0])
    lda points
    sta.z chrout.petscii
    jsr chrout
    // chrout(points[1])
    lda points+1
    sta.z chrout.petscii
    jsr chrout
    // chrout(points[2])
    lda points+2
    sta.z chrout.petscii
    jsr chrout
    // chrout(points[3])
    lda points+3
    sta.z chrout.petscii
    jsr chrout
    // }
    rts
}
// void chrout(__zp(2) volatile char petscii)
chrout: {
    .label petscii = 2
    // asm
    jsr $ffd2
    // }
    rts
}
.segment Data
  points: .byte 1, 2, 3, 4
  /// The capacity of the buffer (n passed to snprintf())
  /// Used to hold state while printing
  __snprintf_capacity: .word 0
  // The number of chars that would have been filled when printing without capacity. Grows even after size>capacity.
  /// Used to hold state while printing
  __snprintf_size: .word 0
