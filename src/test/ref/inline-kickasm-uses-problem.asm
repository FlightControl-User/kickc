  // Atari XL/XE executable XEX file with a single segment
// https://www.atarimax.com/jindroush.atari.org/afmtexe.html
.plugin "dk.camelot64.kickass.xexplugin.AtariXex"
.file [name="inline-kickasm-uses-problem.xex", type="bin", segments="XexFile"]
.segmentdef XexFile [segments="Program", modify="XexFormat", _RunAddr=main]
.segmentdef Program [segments="Code, Data"]
.segmentdef Code [start=$2000]
.segmentdef Data [startAfter="Code"]
    // File Comments
// Variable used in inline kickasm must be __ma
// See https://gitlab.com/camelot/kickc/-/issues/558
  // Global constants and variables

    // constants
  .label OUT = $8000

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call foo
  jsr foo
  // main::@return
  // [2] return 
  rts
.segment Data
  a: .byte $80, $4f, 2, $d
}

    // code segment
.segment Code
  // foo
// void foo(char *x1, char *x2)
foo: {

    // constants

    // variables

  .label a2 = $80
  .label v1 = $81
  .label v2 = $83
    // [3] foo::v1 = (volatile char *) 0 -- pbuz1=pbuc1 
  lda #<0
  sta.z v1
  sta.z v1+1
  // [4] foo::v2 = (char *) 0 -- pbuz1=pbuc1 
  sta.z v2
  sta.z v2+1
  // [5] foo::a2 = 2 -- vbuz1=vbuc1 
  lda #2
  sta.z a2
  // [6] foo::v1 = main::a -- pbuz1=pbuc1 
  lda #<main.a
  sta.z v1
  lda #>main.a
  sta.z v1+1
  // [7] foo::v2 = &foo::a2 -- pbuz1=pbuc1 
  lda #<a2
  sta.z v2
  lda #>a2
  sta.z v2+1
  // kickasm( uses foo::v1 uses foo::v2) {{ lda v1 		sta v2 	 }}
  lda v1
		sta v2
	
  // [9] *OUT = foo::a2 -- _deref_pbuc1=vbuz1 
  lda.z a2
  sta OUT
  // foo::@return
  // [10] return 
  rts
}

    // File Data Internal or Ignore

