// PET BASIC program in the default unbanked RAM.
.file [name="%O", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0401]
.segmentdef Code [start=%P, max=$1fff]
.segmentdef Data [startAfter="Code", max=$1fff]
.segment Basic
:BasicUpstart(%E)
