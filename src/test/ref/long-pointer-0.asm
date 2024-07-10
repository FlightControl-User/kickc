  // Commodore 64 PRG executable file
.file [name="long-pointer-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests creating a long (32bit) pointer on zeropage for 45GS02 flat memory access
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .const long_ptr_zp = long_ptr

    // variables

  .label long_ptr = 2
    // [0] main::long_ptr = $12345678 -- vduz1=vduc1 
  lda #<$12345678
  sta.z long_ptr
  lda #>$12345678
  sta.z long_ptr+1
  lda #<$12345678>>$10
  sta.z long_ptr+2
  lda #>$12345678>>$10
  sta.z long_ptr+3
  // asm { nop lda(long_ptr_zp),y sta$ff  }
  nop
  lda (long_ptr_zp),y
  sta.z $ff
  // main::@return
  // [2] return 
  rts
}

    // File Data Internal or Ignore

