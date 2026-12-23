  // Commodore 64 PRG executable file
.file [name="struct-ptr-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - accessing pointer to struct in memory using arrow operator
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_POINT = 2
  .label OFFSET_STRUCT_POINT_Y = 1

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [0] *main::SCREEN = *((char *)(struct Point *) 4096) -- _deref_pbuc1=_deref_pbuc2 
  lda $1000
  sta SCREEN
  // [1] *(main::SCREEN+1) = *((char *)(struct Point *) 4096+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda $1000+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // [2] *(main::SCREEN+2) = *((char *)(struct Point *) 4096+SIZEOF_STRUCT_POINT) -- _deref_pbuc1=_deref_pbuc2 
  lda $1000+SIZEOF_STRUCT_POINT
  sta SCREEN+2
  // [3] *(main::SCREEN+3) = *((char *)(struct Point *) 4096+SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda $1000+SIZEOF_STRUCT_POINT+OFFSET_STRUCT_POINT_Y
  sta SCREEN+3
  // main::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

