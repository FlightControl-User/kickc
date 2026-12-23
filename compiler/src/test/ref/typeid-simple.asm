  // Commodore 64 PRG executable file
.file [name="typeid-simple.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test typeid() of the different types
  // Global constants and variables

    // constants
  .label TYPEID_VOID = 0
  .label TYPEID_CHAR = 1
  .label TYPEID_SIGNED_CHAR = 2
  .label TYPEID_UNSIGNED_INT = 3
  .label TYPEID_INT = 4
  .label TYPEID_UNSIGNED_LONG = 5
  .label TYPEID_LONG = 6
  .label TYPEID_BOOL = 7
  .label TYPEID_POINTER_CHAR = $11
  .label TYPEID_POINTER_SIGNED_CHAR = $12
  .label TYPEID_POINTER_UNSIGNED_INT = $13
  .label TYPEID_POINTER_INT = $14
  .label TYPEID_POINTER_UNSIGNED_LONG = $15
  .label TYPEID_POINTER_LONG = $16
  .label TYPEID_POINTER_BOOL = $17
  .label TYPEID_POINTER_PROCEDURE = $1f
  .label TYPEID_POINTER_POINTER_CHAR = $21

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = TYPEID_VOID -- _deref_pbuc1=vbuc2 
  // Simple types
  lda #TYPEID_VOID
  sta SCREEN
  // [1] *(main::SCREEN+1) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_CHAR
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_SIGNED_CHAR
  sta SCREEN+2
  // [3] *(main::SCREEN+3) = TYPEID_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #TYPEID_UNSIGNED_INT
  sta SCREEN+3
  // [4] *(main::SCREEN+4) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  lda #TYPEID_INT
  sta SCREEN+4
  // [5] *(main::SCREEN+5) = TYPEID_UNSIGNED_LONG -- _deref_pbuc1=vbuc2 
  lda #TYPEID_UNSIGNED_LONG
  sta SCREEN+5
  // [6] *(main::SCREEN+6) = TYPEID_LONG -- _deref_pbuc1=vbuc2 
  lda #TYPEID_LONG
  sta SCREEN+6
  // [7] *(main::SCREEN+7) = TYPEID_BOOL -- _deref_pbuc1=vbuc2 
  lda #TYPEID_BOOL
  sta SCREEN+7
  // [8] *(main::SCREEN+8) = TYPEID_POINTER_CHAR -- _deref_pbuc1=vbuc2 
  // Pointer types
  lda #TYPEID_POINTER_CHAR
  sta SCREEN+8
  // [9] *(main::SCREEN+9) = TYPEID_POINTER_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_POINTER_SIGNED_CHAR
  sta SCREEN+9
  // [10] *(main::SCREEN+$a) = TYPEID_POINTER_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #TYPEID_POINTER_UNSIGNED_INT
  sta SCREEN+$a
  // [11] *(main::SCREEN+$b) = TYPEID_POINTER_INT -- _deref_pbuc1=vbuc2 
  lda #TYPEID_POINTER_INT
  sta SCREEN+$b
  // [12] *(main::SCREEN+$c) = TYPEID_POINTER_UNSIGNED_LONG -- _deref_pbuc1=vbuc2 
  lda #TYPEID_POINTER_UNSIGNED_LONG
  sta SCREEN+$c
  // [13] *(main::SCREEN+$d) = TYPEID_POINTER_LONG -- _deref_pbuc1=vbuc2 
  lda #TYPEID_POINTER_LONG
  sta SCREEN+$d
  // [14] *(main::SCREEN+$e) = TYPEID_POINTER_BOOL -- _deref_pbuc1=vbuc2 
  lda #TYPEID_POINTER_BOOL
  sta SCREEN+$e
  // [15] *(main::SCREEN+$f) = TYPEID_POINTER_PROCEDURE -- _deref_pbuc1=vbuc2 
  // Pointer to procedure
  lda #TYPEID_POINTER_PROCEDURE
  sta SCREEN+$f
  // [16] *(main::SCREEN+$10) = TYPEID_POINTER_POINTER_CHAR -- _deref_pbuc1=vbuc2 
  // Pointer to pointer
  lda #TYPEID_POINTER_POINTER_CHAR
  sta SCREEN+$10
  // [17] *(main::SCREEN+$28) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  // Test C types
  lda #TYPEID_CHAR
  sta SCREEN+$28
  // [18] *(main::SCREEN+$29) = TYPEID_SIGNED_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_SIGNED_CHAR
  sta SCREEN+$29
  // [19] *(main::SCREEN+$2a) = TYPEID_CHAR -- _deref_pbuc1=vbuc2 
  lda #TYPEID_CHAR
  sta SCREEN+$2a
  // [20] *(main::SCREEN+$2b) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  lda #TYPEID_INT
  sta SCREEN+$2b
  // [21] *(main::SCREEN+$2c) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$2c
  // [22] *(main::SCREEN+$2d) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$2d
  // [23] *(main::SCREEN+$2e) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$2e
  // [24] *(main::SCREEN+$2f) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$2f
  // [25] *(main::SCREEN+$30) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$30
  // [26] *(main::SCREEN+$31) = TYPEID_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$31
  // [27] *(main::SCREEN+$32) = TYPEID_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  lda #TYPEID_UNSIGNED_INT
  sta SCREEN+$32
  // [28] *(main::SCREEN+$33) = TYPEID_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$33
  // [29] *(main::SCREEN+$34) = TYPEID_UNSIGNED_INT -- _deref_pbuc1=vbuc2 
  sta SCREEN+$34
  // [30] *(main::SCREEN+$35) = TYPEID_LONG -- _deref_pbuc1=vbuc2 
  lda #TYPEID_LONG
  sta SCREEN+$35
  // [31] *(main::SCREEN+$36) = TYPEID_LONG -- _deref_pbuc1=vbuc2 
  sta SCREEN+$36
  // [32] *(main::SCREEN+$37) = TYPEID_LONG -- _deref_pbuc1=vbuc2 
  sta SCREEN+$37
  // [33] *(main::SCREEN+$38) = TYPEID_UNSIGNED_LONG -- _deref_pbuc1=vbuc2 
  lda #TYPEID_UNSIGNED_LONG
  sta SCREEN+$38
  // [34] *(main::SCREEN+$39) = TYPEID_UNSIGNED_LONG -- _deref_pbuc1=vbuc2 
  sta SCREEN+$39
  // main::@return
  // [35] return 
  rts
}

    // File Data Internal or Ignore

