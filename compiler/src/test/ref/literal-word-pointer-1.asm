  // Commodore 64 PRG executable file
.file [name="literal-word-pointer-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests assigning a literal word pointer
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call print
  jsr print
  // main::@return
  // [2] return 
  rts
.segment Data
  str: .text "qwe"
  .byte 0
}

    // code segment
.segment Code
  // print
// void print(char *str)
print: {

    // constants

    // variables

    // [3] *((unsigned int *) 128) = (unsigned int)main::str -- _deref_pwuc1=vwuc2 
  lda #<main.str
  sta.z $80
  lda #>main.str
  sta.z $80+1
  // print::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

