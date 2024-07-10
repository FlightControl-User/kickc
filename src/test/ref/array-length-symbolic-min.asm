  // Commodore 64 PRG executable file
.file [name="array-length-symbolic-min.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Illustrates symbolic array lengths
  // Global constants and variables

    // constants
  .label SZ = $f

    // variables

    // code segment
.segment Code
  // main
// Fills the array item by item with $is, where i is the item# and s is the sub#
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::sub#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::sub#2 = main::sub#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] items[main::sub#2] = main::sub#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta items,x
  // [3] main::sub#1 = ++ main::sub#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] if(main::sub#1!=SZ+1) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #SZ+1
  bne __b1
  // main::@return
  // [5] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  items: .fill SZ, 0

