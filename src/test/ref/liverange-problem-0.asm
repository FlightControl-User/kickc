  // Commodore 64 PRG executable file
.file [name="liverange-problem-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(__start)
    // File Comments
// Error where the compiler is reusing the same ZP for two byte* variables.
// SCREEN_1 and SCREEN_2 are both allocated to ZP: 4
// Problem is that outside main() scope statements have zero call-paths and then isStatementAllocationOverlapping() never checks liveranges
// CallPath code must be rewritten to use @begin as the outermost call instead of main()
  // Global constants and variables

    // constants

    // variables

  .label SCREEN_2 = 2
  .label SCREEN_1 = 4
  .label MEM = 6
    // code segment
.segment Code
  // malloc
// __zp(4) char * malloc()
malloc: {

    // constants

    // variables

  .label return_1 = 8
  .label return = $a
    // [12] MEM#0 = ++ MEM#6 -- pbuz1=_inc_pbuz1 
  inc.z MEM
  bne !+
  inc.z MEM+1
!:
  // [13] malloc::return#0 = MEM#0 -- pbuz1=pbuz2 
  lda.z MEM
  sta.z return
  lda.z MEM+1
  sta.z return+1
  // malloc::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [15] *SCREEN_1#0 = 0 -- _deref_pbuz1=vbuc1 
  lda #0
  tay
  sta (SCREEN_1),y
  // [16] *SCREEN_2#0 = 0 -- _deref_pbuz1=vbuc1 
  sta (SCREEN_2),y
  // main::@return
  // [17] return 
  rts
}

    // code segment
.segment Code
  // __start
// void __start()
__start: {

    // constants

    // variables

    // [1] phi from __start to __start::__init1 [phi:__start->__start::__init1]
  // __start::__init1
  // [2] call malloc
  // [11] phi from __start::__init1 to malloc [phi:__start::__init1->malloc]
  // [11] phi MEM#6 = (char *) 1024 [phi:__start::__init1->malloc#0] -- pbuz1=pbuc1 
  lda #<$400
  sta.z MEM
  lda #>$400
  sta.z MEM+1
  jsr malloc
  // [3] malloc::return#2 = malloc::return#0 -- pbuz1=pbuz2 
  lda.z malloc.return
  sta.z malloc.return_1
  lda.z malloc.return+1
  sta.z malloc.return_1+1
  // __start::@2
  // [4] SCREEN_1#0 = malloc::return#2
  // [5] call malloc
  // [11] phi from __start::@2 to malloc [phi:__start::@2->malloc]
  // [11] phi MEM#6 = MEM#0 [phi:__start::@2->malloc#0] -- register_copy 
  jsr malloc
  // [6] malloc::return#3 = malloc::return#0
  // __start::@3
  // [7] SCREEN_2#0 = malloc::return#3
  // [8] phi from __start::@3 to __start::@1 [phi:__start::@3->__start::@1]
  // __start::@1
  // [9] call main
  jsr main
  // __start::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

