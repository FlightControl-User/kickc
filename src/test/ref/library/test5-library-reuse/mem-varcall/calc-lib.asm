  
   .segmentdef Code
   .segmentdef Data

.namespace calc_lib {
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // plus
// __mem() char calc_lib.plus(__mem() char a, __mem() char b)
plus: {

    // constants

    // variables

    // [6] plus::r#0 = plus::a + plus::b -- vbuaa=vbum1_plus_vbum2 
  lda a
  clc
  adc b
  // [7] multiply::d#0 = plus::r#0
  // [8] call multiply
  // [13] phi from plus to multiply [phi:plus->multiply]
  // [13] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr multiply
  // [9] multiply::return#0 = multiply::return#2
  // plus::@1
  // [10] plus::$1 = multiply::return#0
  // [11] plus::return = plus::$1 -- vbum1=vbuaa 
  sta return
  // plus::@return
  // [12] return 
  rts
.segment Data
  a: .byte 0
.segment Data
  b: .byte 0
.segment Data
  return: .byte 0
}

    // code segment
.segment Code
  // min
// __mem() char calc_lib.min(__mem() char a, __mem() char b)
min: {

    // constants

    // variables

    // [0] multiply::d#1 = min::a - min::b -- vbuaa=vbum1_minus_vbum2 
  lda a
  sec
  sbc b
  // [1] call multiply
  // [13] phi from min to multiply [phi:min->multiply]
  // [13] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr multiply
  // [2] multiply::return#1 = multiply::return#2
  // min::@1
  // [3] min::$1 = multiply::return#1
  // [4] min::return = min::$1 -- vbum1=vbuaa 
  sta return
  // min::@return
  // [5] return 
  rts
.segment Data
  a: .byte 0
.segment Data
  b: .byte 0
.segment Data
  return: .byte 0
}

    // code segment
.segment Code
  // multiply
// __register(A) char multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [14] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [15] return 
  rts
}

    // Exported Global Data

} // namespace
