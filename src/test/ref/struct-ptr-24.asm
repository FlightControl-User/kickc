  // Commodore 64 PRG executable file
.file [name="struct-ptr-24.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SIZEOF_STRUCT_FILEENTRY = 2
  .label filesEnd = 0
  .label dir = 0

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label file = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::file#2 = (struct fileentry *) 0 [phi:main->main::@1#0] -- pssz1=pssc1 
  lda #<0
  sta.z file
  sta.z file+1
  // main::@1
__b1:
  // [2] if(main::file#2!=filesEnd) goto main::@2 -- pssz1_neq_pssc1_then_la1 
  lda.z file+1
  cmp #>filesEnd
  bne __b2
  lda.z file
  cmp #<filesEnd
  bne __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] PrintName::file#0 = main::file#2
  // [5] call PrintName
  jsr PrintName
  // main::@3
  // [6] main::file#1 = main::file#2 + SIZEOF_STRUCT_FILEENTRY -- pssz1=pssz1_plus_vbuc1 
  lda #SIZEOF_STRUCT_FILEENTRY
  clc
  adc.z file
  sta.z file
  bcc !+
  inc.z file+1
!:
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::file#2 = main::file#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // PrintName
// void PrintName(__zp(2) struct fileentry *file)
PrintName: {

    // constants

    // variables

  .label file = 2
    // [7] if(PrintName::file#0!=dir) goto PrintName::@return -- pssz1_neq_pssc1_then_la1 
  lda.z file+1
  cmp #>dir
  bne __breturn
  lda.z file
  cmp #<dir
  bne __breturn
  // PrintName::@1
  // [8] *((char *) 199) = 1 -- _deref_pbuc1=vbuc2 
  lda #1
  sta.z $c7
  // PrintName::@return
__breturn:
  // [9] return 
  rts
}

    // File Data Internal or Ignore

