  // Commodore 64 PRG executable file
.file [name="union-8.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal union with C-Standard behavior - union return value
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

  .label d1 = 6
  .label d2 = 8
    // [1] call data
  // [8] phi from main to data [phi:main->data]
  // [8] phi data::i#2 = $1234 [phi:main->data#0] -- vwuz1=vwuc1 
  lda #<$1234
  sta.z data.i
  lda #>$1234
  sta.z data.i+1
  jsr data
  // main::@1
  // [2] *(&main::d1) = memcpy(*(&data::return), union Data, SIZEOF_UNION_DATA) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_UNION_DATA
!:
  lda data.return-1,y
  sta d1-1,y
  dey
  bne !-
  // [3] *SCREEN = *((char *)&main::d1) -- _deref_pbuc1=_deref_pbuc2 
  lda.z d1
  sta SCREEN
  // [4] call data
  // [8] phi from main::@1 to data [phi:main::@1->data]
  // [8] phi data::i#2 = $5678 [phi:main::@1->data#0] -- vwuz1=vwuc1 
  lda #<$5678
  sta.z data.i
  lda #>$5678
  sta.z data.i+1
  jsr data
  // main::@2
  // [5] *(&main::d2) = memcpy(*(&data::return), union Data, SIZEOF_UNION_DATA) -- _deref_pssc1=_deref_pssc2_memcpy_vbuc3 
  ldy #SIZEOF_UNION_DATA
!:
  lda data.return-1,y
  sta d2-1,y
  dey
  bne !-
  // [6] *(SCREEN+1) = *((char *)&main::d2) -- _deref_pbuc1=_deref_pbuc2 
  lda.z d2
  sta SCREEN+1
  // main::@return
  // [7] return 
  rts
}

    // code segment
.segment Code
  // data
// __zp(8) union Data data(__zp(2) unsigned int i)
data: {

    // constants

    // variables

  .label i = 2
  .label return = 4
    // [9] *((unsigned int *)&data::return) = data::i#2 -- _deref_pwuc1=vwuz1 
  lda.z i
  sta.z return
  lda.z i+1
  sta.z return+1
  // data::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

