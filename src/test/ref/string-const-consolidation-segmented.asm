// Tests that identical strings are consolidated
  .segmentdef StringTest
.segmentdef Data
.segmentdef Code
.segment Code
main: {
    rts
}
.segment StringTest
  test: .word __0, __1
  __0: .text "hello"
  .byte 0
  __1: .text "world"
  .byte 0
