  // Commodore 64 PRG executable file
.file [name="word-pointer-iteration-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests simple word pointer iteration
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
  .label SCREEN = $400+$28*6

    // variables

    // [0] main::$0 = byte0  *((unsigned int *) 1024+SIZEOF_UNSIGNED_INT) -- vbuaa=_byte0__deref_pwuc1 
  lda $400+SIZEOF_UNSIGNED_INT
  // [1] *main::SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [2] main::$1 = byte1  *((unsigned int *) 1024+SIZEOF_UNSIGNED_INT) -- vbuaa=_byte1__deref_pwuc1 
  lda $400+SIZEOF_UNSIGNED_INT+1
  // [3] *(main::SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // [4] main::$2 = byte0  *((unsigned int *) 1024+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT) -- vbuaa=_byte0__deref_pwuc1 
  lda $400+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT
  // [5] *(main::SCREEN+2) = main::$2 -- _deref_pbuc1=vbuaa 
  sta SCREEN+2
  // [6] main::$3 = byte1  *((unsigned int *) 1024+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT) -- vbuaa=_byte1__deref_pwuc1 
  lda $400+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT+1
  // [7] *(main::SCREEN+3) = main::$3 -- _deref_pbuc1=vbuaa 
  sta SCREEN+3
  // [8] main::$4 = byte0  *((unsigned int *) 1024+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT-SIZEOF_UNSIGNED_INT) -- vbuaa=_byte0__deref_pwuc1 
  lda $400+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT-SIZEOF_UNSIGNED_INT
  // [9] *(main::SCREEN+4) = main::$4 -- _deref_pbuc1=vbuaa 
  sta SCREEN+4
  // [10] main::$5 = byte1  *((unsigned int *) 1024+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT-SIZEOF_UNSIGNED_INT) -- vbuaa=_byte1__deref_pwuc1 
  lda $400+SIZEOF_UNSIGNED_INT+SIZEOF_UNSIGNED_INT-SIZEOF_UNSIGNED_INT+1
  // [11] *(main::SCREEN+5) = main::$5 -- _deref_pbuc1=vbuaa 
  sta SCREEN+5
  // main::@return
  // [12] return 
  rts
}

    // File Data Internal or Ignore

