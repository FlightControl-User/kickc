  // Commodore 64 PRG executable file
.file [name="inline-kasm-loop.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Example of inline kickasm in a function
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

    // variables

    // [0] *(main::SCREEN+$3e8) = 0 -- _deref_pbuc1=vbuc2 
  lda #0
  sta SCREEN+$3e8
  // kickasm() {{ lda #0         .for (var i = 0; i < 1000; i++) {             sta SCREEN+i         }      }}
  lda #0
        .for (var i = 0; i < 1000; i++) {
            sta SCREEN+i
        }
    
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

