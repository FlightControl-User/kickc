  // Commodore 64 PRG executable file
.file [name="struct-23.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Minimal struct with C-Standard behavior - call return value (not supported yet)
  // Global constants and variables

    // constants
  .label OFFSET_STRUCT_POINT_Y = 1
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label point1 = 2
  .label point2 = 4
    // [1] call getPoint
  // [16] phi from main to getPoint [phi:main->getPoint]
  // [16] phi getPoint::return_y#2 = 3 [phi:main->getPoint#0] -- vbuaa=vbuc1 
  lda #3
  // [16] phi getPoint::return_x#2 = 2 [phi:main->getPoint#1] -- vbuxx=vbuc1 
  ldx #2
  jsr getPoint
  // [2] getPoint::return_x#0 = getPoint::return_x#2
  // [3] getPoint::return_y#0 = getPoint::return_y#2
  // main::@1
  // [4] *((char *)&main::point1) = getPoint::return_x#0 -- _deref_pbuc1=vbuxx 
  stx.z point1
  // [5] *((char *)&main::point1+OFFSET_STRUCT_POINT_Y) = getPoint::return_y#0 -- _deref_pbuc1=vbuaa 
  sta.z point1+OFFSET_STRUCT_POINT_Y
  // [6] *SCREEN = *((char *)&main::point1) -- _deref_pbuc1=_deref_pbuc2 
  txa
  sta SCREEN
  // [7] *(SCREEN+1) = *((char *)&main::point1+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point1+OFFSET_STRUCT_POINT_Y
  sta SCREEN+1
  // [8] call getPoint
  // [16] phi from main::@1 to getPoint [phi:main::@1->getPoint]
  // [16] phi getPoint::return_y#2 = 5 [phi:main::@1->getPoint#0] -- vbuaa=vbuc1 
  lda #5
  // [16] phi getPoint::return_x#2 = 4 [phi:main::@1->getPoint#1] -- vbuxx=vbuc1 
  ldx #4
  jsr getPoint
  // [9] getPoint::return_x#1 = getPoint::return_x#2
  // [10] getPoint::return_y#1 = getPoint::return_y#2
  // main::@2
  // [11] *((char *)&main::point2) = getPoint::return_x#1 -- _deref_pbuc1=vbuxx 
  stx.z point2
  // [12] *((char *)&main::point2+OFFSET_STRUCT_POINT_Y) = getPoint::return_y#1 -- _deref_pbuc1=vbuaa 
  sta.z point2+OFFSET_STRUCT_POINT_Y
  // [13] *(SCREEN+2) = *((char *)&main::point2) -- _deref_pbuc1=_deref_pbuc2 
  txa
  sta SCREEN+2
  // [14] *(SCREEN+3) = *((char *)&main::point2+OFFSET_STRUCT_POINT_Y) -- _deref_pbuc1=_deref_pbuc2 
  lda.z point2+OFFSET_STRUCT_POINT_Y
  sta SCREEN+3
  // main::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // getPoint
// struct Point getPoint(char x, char y)
getPoint: {

    // constants

    // variables

    // getPoint::@return
  // [17] return 
  rts
}

    // File Data Internal or Ignore

