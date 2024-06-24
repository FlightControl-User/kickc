  // Commodore 64 PRG executable file
.file [name="union-7.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior - union parameter
  // Global constants and variables

    // constants
  .label SIZEOF_UNION_DATA = 2
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [0] *(&print::data) = memcpy(*(&data1), union Data, SIZEOF_UNION_DATA) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_UNION_DATA
!:
  lda data1-1,y
  sta print.data-1,y
  dey
  bne !-
  // [1] call print
  // [5] phi from main to print [phi:main->print]
  // [5] phi idx#13 = 0 [phi:main->print#0] -- vbuxx=vbuc1 
  ldx #0
  jsr print
  // main::@1
  // [2] *(&print::data) = memcpy(*(&data2), union Data, SIZEOF_UNION_DATA) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_UNION_DATA
!:
  lda data2-1,y
  sta print.data-1,y
  dey
  bne !-
  // [3] call print
  // [5] phi from main::@1 to print [phi:main::@1->print]
  // [5] phi idx#13 = idx#14 [phi:main::@1->print#0] -- register_copy 
  jsr print
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__zp(2) union Data data)
print: {

    // constants

    // variables

  .label data = 2
    // [6] print::$0 = byte1  *((unsigned int *)&print::data) -- vbuaa=_byte1__deref_pwuc1 
  lda.z data+1
  // [7] SCREEN[idx#13] = print::$0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [8] idx#3 = ++ idx#13 -- vbuxx=_inc_vbuxx 
  inx
  // [9] SCREEN[idx#3] = *((char *)&print::data) -- pbuc1_derefidx_vbuxx=_deref_pbuc2 
  lda.z data
  sta SCREEN,x
  // [10] idx#4 = ++ idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [11] SCREEN[idx#4] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [12] idx#14 = ++ idx#4 -- vbuxx=_inc_vbuxx 
  inx
  // print::@return
  // [13] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  data1: .byte $12
  .fill 1, 0
.segment Data
  data2: .byte $34
  .fill 1, 0

