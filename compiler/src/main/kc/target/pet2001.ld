// PET 2001 PRGs include the byte before the BASIC text.
.file [name="%O", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0400]
.segmentdef Code [start=%P, max=$1fff]
.segmentdef Data [startAfter="Code", max=$1fff]
.segment Basic
.byte 0
:BasicUpstart(%E)
