  // Commodore 64 PRG executable file
.file [name="test-kasm.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test inline KickAssembler code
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

    // main::@1
__b1:
  // kickasm() {{ inc $d020          }}
  // KickAsm inline code
  inc $d020
        
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
// KickAsm data initializer
A:
.byte 1, 2, 3


