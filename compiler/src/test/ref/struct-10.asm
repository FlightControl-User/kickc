  // Commodore 64 PRG executable file
.file [name="struct-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates a problem with pointer sizeof()-rewriting for pointers inside structs
  // Global constants and variables

    // constants
  .label SIZEOF_UNSIGNED_INT = 2

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = *(RADIX_DECIMAL_VALUES+1*SIZEOF_UNSIGNED_INT) -- _deref_pwuc1=_deref_pwuc2 
  lda RADIX_DECIMAL_VALUES+1*SIZEOF_UNSIGNED_INT
  sta SCREEN
  lda RADIX_DECIMAL_VALUES+1*SIZEOF_UNSIGNED_INT+1
  sta SCREEN+1
  // [1] *(main::SCREEN+1*SIZEOF_UNSIGNED_INT) = *(RADIX_DECIMAL_VALUES+1*SIZEOF_UNSIGNED_INT) -- _deref_pwuc1=_deref_pwuc2 
  lda RADIX_DECIMAL_VALUES+1*SIZEOF_UNSIGNED_INT
  sta SCREEN+1*SIZEOF_UNSIGNED_INT
  lda RADIX_DECIMAL_VALUES+1*SIZEOF_UNSIGNED_INT+1
  sta SCREEN+1*SIZEOF_UNSIGNED_INT+1
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  RADIX_DECIMAL_VALUES: .word $2710, $3e8, $64, $a

