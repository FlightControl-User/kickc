  // Commodore 64 PRG executable file
.file [name="pointer-void-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test void pointer - issues when assigning returns from malloc()
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

  .label heap_head = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label buf1 = 6
  .label buf2 = 4
    // [1] call malloc
  // [12] phi from main to malloc [phi:main->malloc]
  // [12] phi heap_head#11 = (char *) 49152 [phi:main->malloc#0] -- pbuz1=pbuc1 
  lda #<$c000
  sta.z heap_head
  lda #>$c000
  sta.z heap_head+1
  jsr malloc
  // [2] malloc::return#0 = malloc::return#2 -- pvoz1=pvoz2 
  lda.z malloc.return_1
  sta.z malloc.return
  lda.z malloc.return_1+1
  sta.z malloc.return+1
  // main::@1
  // [3] main::buf1#0 = (char *)malloc::return#0
  // [4] call malloc
  // [12] phi from main::@1 to malloc [phi:main::@1->malloc]
  // [12] phi heap_head#11 = heap_head#12 [phi:main::@1->malloc#0] -- register_copy 
  jsr malloc
  // [5] malloc::return#1 = malloc::return#2
  // main::@2
  // [6] main::buf2#0 = (char *)malloc::return#1
  // [7] *main::buf1#0 = 'a' -- _deref_pbuz1=vbuc1 
  lda #'a'
  ldy #0
  sta (buf1),y
  // [8] *main::buf2#0 = 'b' -- _deref_pbuz1=vbuc1 
  lda #'b'
  sta (buf2),y
  // [9] *SCREEN = *main::buf1#0 -- _deref_pbuc1=_deref_pbuz1 
  lda (buf1),y
  sta SCREEN
  // [10] *(SCREEN+1) = *main::buf2#0 -- _deref_pbuc1=_deref_pbuz1 
  lda (buf2),y
  sta SCREEN+1
  // main::@return
  // [11] return 
  rts
}

    // code segment
.segment Code
  // malloc
// __zp(4) void * malloc()
malloc: {

    // constants

    // variables

  .label return_1 = 4
  .label return = 6
    // [13] heap_head#12 = ++ heap_head#11 -- pbuz1=_inc_pbuz1 
  inc.z heap_head
  bne !+
  inc.z heap_head+1
!:
  // [14] malloc::return#2 = (void *)heap_head#12 -- pvoz1=pvoz2 
  lda.z heap_head
  sta.z return_1
  lda.z heap_head+1
  sta.z return_1+1
  // malloc::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

