  // Commodore 64 PRG executable file
.file [name="null-constant-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the NULL pointer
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

    // variables

    // [1] call get
  // [10] phi from main to get [phi:main->get]
  // [10] phi get::ptr#2 = main::SCREEN [phi:main->get#0] -- pbuz1=pbuc1 
  lda #<SCREEN
  sta.z get.ptr
  lda #>SCREEN
  sta.z get.ptr+1
  jsr get
  // [2] get::return#0 = get::return#4
  // main::@1
  // [3] main::$0 = get::return#0
  // [4] *(main::SCREEN+1) = main::$0 -- _deref_pbuc1=vbuaa 
  sta SCREEN+1
  // [5] call get
  // [10] phi from main::@1 to get [phi:main::@1->get]
  // [10] phi get::ptr#2 = 0 [phi:main::@1->get#0] -- pbuz1=vbuc1 
  lda #<0
  sta.z get.ptr
  sta.z get.ptr+1
  jsr get
  // [6] get::return#1 = get::return#4
  // main::@2
  // [7] main::$1 = get::return#1
  // [8] *main::SCREEN = main::$1 -- _deref_pbuc1=vbuaa 
  sta SCREEN
  // main::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // get
// __register(A) char get(__zp(2) char *ptr)
get: {

    // constants

    // variables

  .label ptr = 2
    // [11] if(0!=get::ptr#2) goto get::@1 -- 0_neq_pbuz1_then_la1 
  lda.z ptr
  ora.z ptr+1
  bne __b1
  // [13] phi from get to get::@return [phi:get->get::@return]
  // [13] phi get::return#4 = 0 [phi:get->get::@return#0] -- vbuaa=vbuc1 
  lda #0
  rts
  // get::@1
__b1:
  // [12] get::return#2 = *get::ptr#2 -- vbuaa=_deref_pbuz1 
  ldy #0
  lda (ptr),y
  // [13] phi from get::@1 to get::@return [phi:get::@1->get::@return]
  // [13] phi get::return#4 = get::return#2 [phi:get::@1->get::@return#0] -- register_copy 
  // get::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

