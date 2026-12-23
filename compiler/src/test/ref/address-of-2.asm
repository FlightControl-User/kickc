  // Commodore 64 PRG executable file
.file [name="address-of-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Test address-of by assigning the affected variable in multiple ways
  // Global constants and variables

    // constants

    // variables

  .label val = 2
    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN1 = $400
  .label SCREEN2 = SCREEN1+$28
  // Use address-of - hereafter all versions of val must be in the same memory
  .label ptr = val

    // variables

    // [5] *main::SCREEN1 = val -- _deref_pbuc1=vbuz1 
  lda.z val
  sta SCREEN1
  // [6] *main::SCREEN2 = '.' -- _deref_pbuc1=vbuc2 
  lda #'.'
  sta SCREEN2
  // [7] val = 1 -- vbuz1=vbuc1 
  // Here we have not yet used address-of - so val can be versioned freely
  lda #1
  sta.z val
  // [8] *(main::SCREEN1+1) = val -- _deref_pbuc1=vbuz1 
  sta SCREEN1+1
  // [9] *(main::SCREEN2+1) = '.' -- _deref_pbuc1=vbuc2 
  lda #'.'
  sta SCREEN2+1
  // [10] val = 2 -- vbuz1=vbuc1 
  // Set value directly
  lda #2
  sta.z val
  // [11] *(main::SCREEN1+2) = val -- _deref_pbuc1=vbuz1 
  sta SCREEN1+2
  // [12] *(main::SCREEN2+2) = *main::ptr -- _deref_pbuc1=_deref_pbuc2 
  lda.z ptr
  sta SCREEN2+2
  // [13] *main::ptr = 3 -- _deref_pbuc1=vbuc2 
  // Set value through pointer
  lda #3
  sta.z ptr
  // [14] *(main::SCREEN1+3) = val -- _deref_pbuc1=vbuz1 
  lda.z val
  sta SCREEN1+3
  // [15] *(main::SCREEN2+3) = *main::ptr -- _deref_pbuc1=_deref_pbuc2 
  lda.z ptr
  sta SCREEN2+3
  // [16] call setv
  // Set value directly in a call
  jsr setv
  // main::@1
  // [17] *(main::SCREEN1+4) = val -- _deref_pbuc1=vbuz1 
  lda.z val
  sta SCREEN1+4
  // [18] *(main::SCREEN2+4) = *main::ptr -- _deref_pbuc1=_deref_pbuc2 
  lda.z ptr
  sta SCREEN2+4
  // [19] call setp
  // Set value through pointer in a call
  jsr setp
  // main::@2
  // [20] *(main::SCREEN1+5) = val -- _deref_pbuc1=vbuz1 
  lda.z val
  sta SCREEN1+5
  // [21] *(main::SCREEN2+5) = *main::ptr -- _deref_pbuc1=_deref_pbuc2 
  lda.z ptr
  sta SCREEN2+5
  // main::@return
  // [22] return 
  rts
}

    // code segment
.segment Code
  // setv
// void setv(char v)
setv: {

    // constants
  .const v = 4

    // variables

    // [23] val = setv::v#0 -- vbuz1=vbuc1 
  lda #v
  sta.z val
  // setv::@return
  // [24] return 
  rts
}

    // code segment
.segment Code
  // setp
// void setp(char *p, char v)
setp: {

    // constants
  .const v = 5

    // variables

    // [25] *main::ptr = setp::v#0 -- _deref_pbuc1=vbuc2 
  lda #v
  sta.z main.ptr
  // setp::@return
  // [26] return 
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
  // [1] val = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z val
  // [2] phi from __start::__init1 to __start::@1 [phi:__start::__init1->__start::@1]
  // __start::@1
  // [3] call main
  jsr main
  // __start::@return
  // [4] return 
  rts
}

    // File Data Internal or Ignore

