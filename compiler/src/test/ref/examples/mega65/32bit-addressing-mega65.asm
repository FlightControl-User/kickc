  .cpu _45gs02// MEGA65 platform PRG executable starting in MEGA65 mode.
.file [name="32bit-addressing-mega65.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$2001]
.segmentdef Code [start=$2017]
.segmentdef Data [startAfter="Code"]
.segment Basic
.byte $0a, $20, $0a, $00, $fe, $02, $20, $30, $00       // 10 BANK 0
.byte $15, $20, $14, $00, $9e, $20                      // 20 SYS 
.text toIntString(__start)                                   //         NNNN
.byte $00, $00, $00                                     // 
    // File Comments
// 32-bit addressing using the new addressing mode
// Absolute 32-bit address to use for storing/loading data
  // Global constants and variables

    // constants
  // The address of the coloir RAM in MEGA65 main memory
  .label MEGA65_MEM_COLOR_RAM = $ff80000

    // variables

  .label ADDR32 = 0
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [5] ADDR32 = MEGA65_MEM_COLOR_RAM -- vduz1=vduc1 
  // Modify Color Ram using 32-bit addressing
  lda #<MEGA65_MEM_COLOR_RAM
  sta.z ADDR32
  lda #>MEGA65_MEM_COLOR_RAM
  sta.z ADDR32+1
  lda #<MEGA65_MEM_COLOR_RAM>>$10
  sta.z ADDR32+2
  lda #>MEGA65_MEM_COLOR_RAM>>$10
  sta.z ADDR32+3
  // asm { ldz#0 !: tza sta((ADDR32)),z inz cpz#80 bne!-  }
  ldz #0
!:
  tza
  sta ((ADDR32)),z
  inz
  cpz #$50
  bne !-
  // [7] ADDR32 = $800 -- vduz1=vduc1 
  // Modify Screen using 32-bit addressing
  lda #<$800
  sta.z ADDR32
  lda #>$800
  sta.z ADDR32+1
  lda #<$800>>$10
  sta.z ADDR32+2
  lda #>$800>>$10
  sta.z ADDR32+3
  // asm { lda#'*' ldz#79 !: sta((ADDR32)),z dez bpl!-  }
  lda #'*'
  ldz #$4f
!:
  sta ((ADDR32)),z
  dez
  bpl !-
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // __start::__init1
  // [1] ADDR32 = 0 -- vduz1=vduc1 
  lda #<0
  sta.z ADDR32
  sta.z ADDR32+1
  lda #<0>>$10
  sta.z ADDR32+2
  lda #>0>>$10
  sta.z ADDR32+3
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

