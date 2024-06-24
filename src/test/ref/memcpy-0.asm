  // Commodore 64 PRG executable file
.file [name="memcpy-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test memcpy - copy charset and screen using memcpy() from stdlib string
  // Global constants and variables

    // constants
  /// RAM in 0xA000, 0xE000 CHAR ROM in 0xD000
  .label PROCPORT_RAM_CHARROM = 1
  /// BASIC in 0xA000, I/O in 0xD000, KERNEL in 0xE000
  .label PROCPORT_BASIC_KERNEL_IO = 7
  /// $D018 VIC-II base addresses
  // @see #VICII_MEMORY
  .label D018 = $d018
  /// Processor Port Register controlling RAM/ROM configuration and the datasette
  .label PROCPORT = 1
  /// The address of the CHARGEN character set
  .label CHARGEN = $d000
  .label CHARSET = $2000
  .label SCREEN = $400
  .label SCREEN_COPY = $2400

    // variables

    // code segment
.segment Code
  // memcpy
// Copy block of memory (forwards)
// Copies the values of num bytes from the location pointed to by source directly to the memory block pointed to by destination.
// void * memcpy(__zp(4) void *destination, __zp(2) void *source, __zp(6) unsigned int num)
memcpy: {

    // constants

    // variables

  .label src_end = 2
  .label dst = 4
  .label src = 6
  .label num = 2
  .label destination = 4
  .label source = 6
    // [11] memcpy::src_end#0 = (char *)memcpy::source#2 + memcpy::num#2 -- pbuz1=pbuz2_plus_vwuz1 
  clc
  lda.z src_end
  adc.z source
  sta.z src_end
  lda.z src_end+1
  adc.z source+1
  sta.z src_end+1
  // [12] memcpy::src#4 = (char *)memcpy::source#2
  // [13] memcpy::dst#4 = (char *)memcpy::destination#2
  // [14] phi from memcpy memcpy::@2 to memcpy::@1 [phi:memcpy/memcpy::@2->memcpy::@1]
  // [14] phi memcpy::dst#2 = memcpy::dst#4 [phi:memcpy/memcpy::@2->memcpy::@1#0] -- register_copy 
  // [14] phi memcpy::src#2 = memcpy::src#4 [phi:memcpy/memcpy::@2->memcpy::@1#1] -- register_copy 
  // memcpy::@1
__b1:
  // [15] if(memcpy::src#2!=memcpy::src_end#0) goto memcpy::@2 -- pbuz1_neq_pbuz2_then_la1 
  lda.z src+1
  cmp.z src_end+1
  bne __b2
  lda.z src
  cmp.z src_end
  bne __b2
  // memcpy::@return
  // [16] return 
  rts
  // memcpy::@2
__b2:
  // [17] *memcpy::dst#2 = *memcpy::src#2 -- _deref_pbuz1=_deref_pbuz2 
  ldy #0
  lda (src),y
  sta (dst),y
  // [18] memcpy::dst#1 = ++ memcpy::dst#2 -- pbuz1=_inc_pbuz1 
  inc.z dst
  bne !+
  inc.z dst+1
!:
  // [19] memcpy::src#1 = ++ memcpy::src#2 -- pbuz1=_inc_pbuz1 
  inc.z src
  bne !+
  inc.z src+1
!:
  jmp __b1
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const toD0181_return = (>(SCREEN_COPY&$3fff)*4)|(>CHARSET)/4&$f

    // variables

    // [1] phi from main to main::toD0181 [phi:main->main::toD0181]
  // main::toD0181
  // main::@1
  // [2] *D018 = main::toD0181_return#0 -- _deref_pbuc1=vbuc2 
  lda #toD0181_return
  sta D018
  // [3] call memcpy
  // [10] phi from main::@1 to memcpy [phi:main::@1->memcpy]
  // [10] phi memcpy::num#2 = $400 [phi:main::@1->memcpy#0] -- vwuz1=vwuc1 
  lda #<$400
  sta.z memcpy.num
  lda #>$400
  sta.z memcpy.num+1
  // [10] phi memcpy::destination#2 = (void *)SCREEN_COPY [phi:main::@1->memcpy#1] -- pvoz1=pvoc1 
  lda #<SCREEN_COPY
  sta.z memcpy.destination
  lda #>SCREEN_COPY
  sta.z memcpy.destination+1
  // [10] phi memcpy::source#2 = (void *)SCREEN [phi:main::@1->memcpy#2] -- pvoz1=pvoc1 
  lda #<SCREEN
  sta.z memcpy.source
  lda #>SCREEN
  sta.z memcpy.source+1
  jsr memcpy
  // main::@2
  // asm { sei  }
  sei
  // [5] *PROCPORT = PROCPORT_RAM_CHARROM -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_RAM_CHARROM
  sta.z PROCPORT
  // [6] call memcpy
  // [10] phi from main::@2 to memcpy [phi:main::@2->memcpy]
  // [10] phi memcpy::num#2 = $800 [phi:main::@2->memcpy#0] -- vwuz1=vwuc1 
  lda #<$800
  sta.z memcpy.num
  lda #>$800
  sta.z memcpy.num+1
  // [10] phi memcpy::destination#2 = (void *)CHARSET [phi:main::@2->memcpy#1] -- pvoz1=pvoc1 
  lda #<CHARSET
  sta.z memcpy.destination
  lda #>CHARSET
  sta.z memcpy.destination+1
  // [10] phi memcpy::source#2 = (void *)CHARGEN [phi:main::@2->memcpy#2] -- pvoz1=pvoc1 
  lda #<CHARGEN
  sta.z memcpy.source
  lda #>CHARGEN
  sta.z memcpy.source+1
  jsr memcpy
  // main::@3
  // [7] *PROCPORT = PROCPORT_BASIC_KERNEL_IO -- _deref_pbuc1=vbuc2 
  lda #PROCPORT_BASIC_KERNEL_IO
  sta.z PROCPORT
  // asm { cli  }
  cli
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

