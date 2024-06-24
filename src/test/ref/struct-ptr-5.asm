  // Commodore 64 PRG executable file
.file [name="struct-ptr-5.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct - simple linked list implemented using pointers
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_ENTRY = 3
  .label OFFSET_STRUCT_ENTRY_NEXT = 1
  .label ENTRIES = $1000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  // Run through the linked list
  .label SCREEN = $400
  .label entry1 = ENTRIES+1*SIZEOF_STRUCT_ENTRY
  .label entry2 = ENTRIES+2*SIZEOF_STRUCT_ENTRY

    // variables

  .label entry = 2
    // [0] *((struct Entry **)ENTRIES+OFFSET_STRUCT_ENTRY_NEXT) = main::entry2#0 -- _deref_qssc1=pssc2 
  lda #<entry2
  sta ENTRIES+OFFSET_STRUCT_ENTRY_NEXT
  lda #>entry2
  sta ENTRIES+OFFSET_STRUCT_ENTRY_NEXT+1
  // [1] *((char *)ENTRIES) = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta ENTRIES
  // [2] *((struct Entry **)main::entry2#0+OFFSET_STRUCT_ENTRY_NEXT) = main::entry1#0 -- _deref_qssc1=pssc2 
  lda #<entry1
  sta entry2+OFFSET_STRUCT_ENTRY_NEXT
  lda #>entry1
  sta entry2+OFFSET_STRUCT_ENTRY_NEXT+1
  // [3] *((char *)main::entry2#0) = 2 -- _deref_pbuc1=vbuc2 
  lda #2
  sta entry2
  // [4] *((struct Entry **)main::entry1#0+OFFSET_STRUCT_ENTRY_NEXT) = (struct Entry *) 0 -- _deref_qssc1=pssc2 
  lda #<0
  sta entry1+OFFSET_STRUCT_ENTRY_NEXT
  sta entry1+OFFSET_STRUCT_ENTRY_NEXT+1
  // [5] *((char *)main::entry1#0) = 3 -- _deref_pbuc1=vbuc2 
  lda #3
  sta entry1
  // [6] phi from main to main::@1 [phi:main->main::@1]
  // [6] phi main::idx#5 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [6] phi main::entry#2 = ENTRIES [phi:main->main::@1#1] -- pssz1=pssc1 
  lda #<ENTRIES
  sta.z entry
  lda #>ENTRIES
  sta.z entry+1
  // main::@1
__b1:
  // [7] if((struct Entry *)0!=main::entry#2) goto main::@2 -- pssc1_neq_pssz1_then_la1 
  lda.z entry+1
  cmp #>0
  bne __b2
  lda.z entry
  cmp #<0
  bne __b2
  // main::@return
  // [8] return 
  rts
  // main::@2
__b2:
  // [9] main::$2 = '0' + *((char *)main::entry#2) -- vbuaa=vbuc1_plus__deref_pbuz1 
  lda #'0'
  clc
  ldy #0
  adc (entry),y
  // [10] main::SCREEN[main::idx#5] = main::$2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [11] main::idx#1 = ++ main::idx#5 -- vbuxx=_inc_vbuxx 
  inx
  // [12] main::$3 = byte0  ((struct Entry **)main::entry#2)[OFFSET_STRUCT_ENTRY_NEXT] -- vbuaa=_byte0_qssz1_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_ENTRY_NEXT
  lda (entry),y
  // [13] main::SCREEN[main::idx#1] = main::$3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [14] main::idx#2 = ++ main::idx#1 -- vbuxx=_inc_vbuxx 
  inx
  // [15] main::$4 = byte1  ((struct Entry **)main::entry#2)[OFFSET_STRUCT_ENTRY_NEXT] -- vbuaa=_byte1_qssz1_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_ENTRY_NEXT+1
  lda (entry),y
  // [16] main::SCREEN[main::idx#2] = main::$4 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [17] main::idx#3 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [18] main::SCREEN[main::idx#3] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [19] main::idx#4 = ++ main::idx#3 -- vbuxx=_inc_vbuxx 
  inx
  // [20] main::entry#1 = ((struct Entry **)main::entry#2)[OFFSET_STRUCT_ENTRY_NEXT] -- pssz1=qssz1_derefidx_vbuc1 
  ldy #OFFSET_STRUCT_ENTRY_NEXT
  lda (entry),y
  pha
  iny
  lda (entry),y
  sta.z entry+1
  pla
  sta.z entry
  // [6] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [6] phi main::idx#5 = main::idx#4 [phi:main::@2->main::@1#0] -- register_copy 
  // [6] phi main::entry#2 = main::entry#1 [phi:main::@2->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

