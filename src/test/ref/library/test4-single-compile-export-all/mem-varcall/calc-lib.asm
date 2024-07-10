  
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
// __register(A) char calc_lib.plus(__register(A) char a, __mem() char b)
plus: {

    // constants

    // variables

    // [10] plus::r#0 = plus::a#0 + plus::b#0 -- vbuaa=vbuaa_plus_vbum1 
  clc
  adc b_1
  // [11] multiply::d#0 = plus::r#0
  // [12] call multiply
  // [0] phi from plus to multiply [phi:plus->multiply]
  // [0] phi multiply::d#2 = multiply::d#0 [phi:plus->multiply#0] -- register_copy 
  jsr calc_lib.multiply
  // [13] multiply::return#0 = multiply::return#2
  // plus::@1
  // [14] plus::return#0 = multiply::return#0
  // plus::@return
  // [15] return 
  rts
.segment Data
  b_1: .byte 0
}

    // code segment
.segment Code
  // min
// __register(A) char calc_lib.min(__register(A) char a, __mem() char b)
min: {

    // constants

    // variables

    // [4] multiply::d#1 = min::a#0 - min::b#0 -- vbuaa=vbuaa_minus_vbum1 
  sec
  sbc b_1
  // [5] call multiply
  // [0] phi from min to multiply [phi:min->multiply]
  // [0] phi multiply::d#2 = multiply::d#1 [phi:min->multiply#0] -- register_copy 
  jsr calc_lib.multiply
  // [6] multiply::return#1 = multiply::return#2
  // min::@1
  // [7] min::return#0 = multiply::return#1
  // min::@return
  // [8] return 
  rts
.segment Data
  b_1: .byte 0
}

    // code segment
.segment Code
  // multiply
// __register(A) char calc_lib.multiply(__register(A) char d)
multiply: {

    // constants

    // variables

    // [1] multiply::return#2 = multiply::d#2 << 1 -- vbuaa=vbuaa_rol_1 
  asl
  // multiply::@return
  // [2] return 
  rts
}

    // Exported Global Data

} // namespace
