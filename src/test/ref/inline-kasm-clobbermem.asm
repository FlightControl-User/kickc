  // Commodore 64 PRG executable file
.file [name="inline-kasm-clobbermem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrate problem with inline kasm clobbering memory
// And the ASM peephole optimizer not realizing this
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

  .label tile = 2
    // [0] main::tile = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z tile
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  tax
  // main::@1
__b1:
  // [2] if(main::i#2<$a) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$a
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // kickasm( uses main::tile) {{ lda #4             sta tile             lda #2             sta $02          }}
  lda #4
            sta tile
            lda #2
            sta $02
        
  // [5] main::SCREEN[main::i#2] = main::tile -- pbuc1_derefidx_vbuxx=vbuz1 
  lda.z tile
  sta SCREEN,x
  // [6] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

