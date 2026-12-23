  // Commodore 64 PRG executable file
.file [name="intermediates-struct.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test intermediate vars
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_DATA_D = 1
  .label SIZEOF_STRUCT_DATA = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label x = 6
  .label y = 8
    // [1] call sum
  // [8] phi from main to sum [phi:main->sum]
  // [8] phi sum::b#2 = 2 [phi:main->sum#0] -- vbuxx=vbuc1 
  ldx #2
  // [8] phi sum::a#2 = 1 [phi:main->sum#1] -- vbuaa=vbuc1 
  lda #1
  jsr sum
  // main::@1
  // [2] *(&main::x) = memcpy(*(&sum::return), struct Data, SIZEOF_STRUCT_DATA) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_DATA
!:
  lda sum.return-1,y
  sta x-1,y
  dey
  bne !-
  // [3] *SCREEN = *((char *)&main::x) -- _deref_pbuc1=_deref_pbuc2 
  lda.z x
  sta SCREEN
  // [4] call sum
  // [8] phi from main::@1 to sum [phi:main::@1->sum]
  // [8] phi sum::b#2 = 4 [phi:main::@1->sum#0] -- vbuxx=vbuc1 
  ldx #4
  // [8] phi sum::a#2 = 3 [phi:main::@1->sum#1] -- vbuaa=vbuc1 
  lda #3
  jsr sum
  // main::@2
  // [5] *(&main::y) = memcpy(*(&sum::return), struct Data, SIZEOF_STRUCT_DATA) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_DATA
!:
  lda sum.return-1,y
  sta y-1,y
  dey
  bne !-
  // [6] *(SCREEN+1) = *((char *)&main::y+OFFSET_STRUCT_DATA_D) -- _deref_pbuc1=_deref_pbuc2 
  lda.z y+OFFSET_STRUCT_DATA_D
  sta SCREEN+1
  // main::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // sum
// __zp(6) struct Data sum(__register(A) char a, __register(X) char b)
sum: {

    // constants

    // variables

  .label d = 2
  .label return = 4
    // [9] sum::$0 = sum::a#2 + sum::b#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [10] *((char *)&sum::d) = sum::$0 -- _deref_pbuc1=vbuaa 
  sta.z d
  // [11] *((char *)&sum::d+OFFSET_STRUCT_DATA_D) = sum::b#2 -- _deref_pbuc1=vbuxx 
  stx.z d+OFFSET_STRUCT_DATA_D
  // [12] *(&sum::return) = memcpy(*(&sum::d), struct Data, SIZEOF_STRUCT_DATA) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_DATA
!:
  lda d-1,y
  sta return-1,y
  dey
  bne !-
  // sum::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore

