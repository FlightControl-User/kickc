  // Commodore 64 PRG executable file
.file [name="procedure-declare-10.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(memcpy)
    // File Comments
// Complex procedure declaration and definition.
  // Global constants and variables

    // constants
  .label SIZEOF_CHAR = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(void *destination, void *source, unsigned int num)
memcpy: {

    // constants
  .const num = $c*SIZEOF_CHAR
  .label destination = SCREEN
  .label source = STRING
  .label src_end = source+num

    // variables

  .label dst = 4
  .label src = 2
    // [1] phi from memcpy to memcpy::@1 [phi:memcpy->memcpy::@1]
  // [1] phi memcpy::dst#2 = (char *)memcpy::destination#0 [phi:memcpy->memcpy::@1#0] -- pbuz1=pbuc1 
  lda #<destination
  sta.z dst
  lda #>destination
  sta.z dst+1
  // [1] phi memcpy::src#2 = (char *)memcpy::source#0 [phi:memcpy->memcpy::@1#1] -- pbuz1=pbuc1 
  lda #<source
  sta.z src
  lda #>source
  sta.z src+1
  // memcpy::@1
__b1:
  // [2] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuc1_then_la1 
  lda.z src+1
  cmp #>src_end
  bne __b2
  lda.z src
  cmp #<src_end
  bne __b2
  // memcpy::@return
  // [3] return 
  rts
  // memcpy::@2
__b2:
  // [4] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [5] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [6] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  // [1] phi from memcpy::@2 to memcpy::@1 [phi:memcpy::@2->memcpy::@1]
  // [1] phi memcpy::dst#2 = memcpy::dst#1 [phi:memcpy::@2->memcpy::@1#0] -- register_copy 
  // [1] phi memcpy::src#2 = memcpy::src#1 [phi:memcpy::@2->memcpy::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  STRING: .text "hello world"
  .byte 0

