  // Commodore 64 PRG executable file
.file [name="struct-ptr-12-ref.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Reference file for Minimal struct -  using address-of
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400
  .label q = p

    // variables

  .label p = 2
    // [0] main::p = 2w=3 -- vwuz1=vwuc1 
  lda #<2*$100+3
  sta.z p
  lda #>2*$100+3
  sta.z p+1
  // [1] main::$0 = byte0  *main::q -- vbuaa=_byte0__deref_pwuc1 
  lda.z q
  // [2] *main::SCREEN = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // [3] main::$1 = byte1  *main::q -- vbuaa=_byte1__deref_pwuc1 
  lda.z q+1
  // [4] *(main::SCREEN+1) = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore

