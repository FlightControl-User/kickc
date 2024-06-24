  // Commodore 64 PRG executable file
.file [name="varcall-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test __varcall calling convention
// Struct return value
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_COLS_BG = 1
  .label SIZEOF_STRUCT_COLS = 2
  .label COLS = $d020

    // variables

    // code segment
.segment Code
  // make
// struct Cols make(__zp(2) char v)
make: {

    // constants

    // variables

  .label v = 2
  .label return_bg = 3
  .label return_border = 4
    // [15] make::c_border#1 = make::v -- vbuxx=vbuz1 
  ldx.z v
  // [16] make::$0 = make::v + make::v -- vbuaa=vbuz1_plus_vbuz1 
  txa
  asl
  // [17] make::c_bg#1 = make::$0
  // [18] make::return_border = make::c_border#1 -- vbuz1=vbuxx 
  stx.z return_border
  // [19] make::return_bg = make::c_bg#1 -- vbuz1=vbuaa 
  sta.z return_bg
  // make::@return
  // [20] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] make::v = 1 -- vbuz1=vbuc1 
  lda #1
  sta.z make.v
  // [1] callexecute make  -- call_vprc1 
  jsr make
  // [2] main::$0_border = make::return_border -- vbuxx=vbuz1 
  ldx.z make.return_border
  // [3] main::$0_bg = make::return_bg -- vbuaa=vbuz1 
  lda.z make.return_bg
  // [4] *((char *)&a) = main::$0_border -- _deref_pbuc1=vbuxx 
  stx a
  // [5] *((char *)&a+OFFSET_STRUCT_COLS_BG) = main::$0_bg -- _deref_pbuc1=vbuaa 
  sta a+OFFSET_STRUCT_COLS_BG
  // [6] *COLS = memcpy(*(&a), struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_COLS
!:
  lda a-1,y
  sta COLS-1,y
  dey
  bne !-
  // [7] make::v = 2 -- vbuz1=vbuc1 
  lda #2
  sta.z make.v
  // [8] callexecute make  -- call_vprc1 
  jsr make
  // [9] main::$1_border = make::return_border -- vbuxx=vbuz1 
  ldx.z make.return_border
  // [10] main::$1_bg = make::return_bg -- vbuaa=vbuz1 
  lda.z make.return_bg
  // [11] *((char *)&a) = main::$1_border -- _deref_pbuc1=vbuxx 
  stx a
  // [12] *((char *)&a+OFFSET_STRUCT_COLS_BG) = main::$1_bg -- _deref_pbuc1=vbuaa 
  sta a+OFFSET_STRUCT_COLS_BG
  // [13] *COLS = memcpy(*(&a), struct Cols, SIZEOF_STRUCT_COLS) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_STRUCT_COLS
!:
  lda a-1,y
  sta COLS-1,y
  dey
  bne !-
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  a: .fill SIZEOF_STRUCT_COLS, 0

