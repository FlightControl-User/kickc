  // Commodore 64 PRG executable file
.file [name="varcall-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Pointer to Struct parameter & return value
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_COLS = 2
  .label OFFSET_STRUCT_COLS_BG = 1
  .label COLS = $d020

    // variables

    // code segment
.segment Code
  // min
// __zp(2) struct Cols * min(__zp(2) struct Cols *a, __zp(4) struct Cols *b)
min: {

    // constants

    // variables

  .label a = 2
  .label b = 4
  .label return = 2
    // [14] if(((char *)min::a)[OFFSET_STRUCT_COLS_BG]<((char *)min::b)[OFFSET_STRUCT_COLS_BG]) goto min::@1 -- pbuz1_derefidx_vbuc1_lt_pbuz2_derefidx_vbuc1_then_la1 
  ldy #OFFSET_STRUCT_COLS_BG
  lda (b),y
  cmp (a),y
  bcc __breturn
  // min::@2
  // [15] min::return = min::b -- pssz1=pssz2 
  lda.z b
  sta.z return
  lda.z b+1
  sta.z return+1
  // min::@return
__breturn:
  // [16] return 
  rts
  // min::@1
  // [17] min::return = min::a
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label a = 6
  .label b = 8
  .label c = $a
  .label m = 2
    // [0] *(&main::a) = memcpy(*(&$0), struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_COLS
!:
  lda __0-1,y
  sta a-1,y
  dey
  bne !-
  // [1] *(&main::b) = memcpy(*(&$1), struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_COLS
!:
  lda __1-1,y
  sta b-1,y
  dey
  bne !-
  // [2] *(&main::c) = memcpy(*(&$2), struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_COLS
!:
  lda __2-1,y
  sta c-1,y
  dey
  bne !-
  // [3] min::a = &main::a -- pssz1=pssc1 
  lda #<a
  sta.z min.a
  lda #>a
  sta.z min.a+1
  // [4] min::b = &main::b -- pssz1=pssc1 
  lda #<b
  sta.z min.b
  lda #>b
  sta.z min.b+1
  // [5] callexecute min  -- call_vprc1 
  jsr min
  // [6] main::m#0 = min::return
  // [7] *COLS = memcpy(*main::m#0, struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssz1_memcpy_vbuc2 
  ldx #SIZEOF_STRUCT_COLS
  ldy #0
!:
  lda (m),y
  sta COLS,y
  iny
  dex
  bne !-
  // [8] min::a = main::m#0
  // [9] min::b = &main::c -- pssz1=pssc1 
  lda #<c
  sta.z min.b
  lda #>c
  sta.z min.b+1
  // [10] callexecute min  -- call_vprc1 
  jsr min
  // [11] main::m#1 = min::return
  // [12] *COLS = memcpy(*main::m#1, struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssz1_memcpy_vbuc2 
  ldx #SIZEOF_STRUCT_COLS
  ldy #0
!:
  lda (m),y
  sta COLS,y
  iny
  dex
  bne !-
  // main::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  __0: .byte 1, 7
.segment Data
  __1: .byte 2, 6
.segment Data
  __2: .byte 3, 5

