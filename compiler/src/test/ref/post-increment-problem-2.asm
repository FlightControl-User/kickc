  // Commodore 64 PRG executable file
.file [name="post-increment-problem-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label screen = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label offset = $28*$a

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::x#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::x#2<$fe) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$fe
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [5] call incscreen
  jsr incscreen
  // main::@3
  // [6] main::x#1 = ++ main::x#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::x#2 = main::x#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
}

    // code segment
.segment Code
  // incscreen
// void incscreen(unsigned int ptr)
incscreen: {

    // constants

    // variables

    // [7] *(screen+main::offset) = -- *(screen+main::offset) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec screen+main.offset
  // [8] *(screen+main::offset+1) = -- *(screen+main::offset+1) -- _deref_pbuc1=_dec__deref_pbuc1 
  dec screen+main.offset+1
  // [9] *(screen+main::offset) = ++ *(screen+main::offset) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc screen+main.offset
  // [10] *(screen+main::offset+1) = ++ *(screen+main::offset+1) -- _deref_pbuc1=_inc__deref_pbuc1 
  inc screen+main.offset+1
  // incscreen::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

