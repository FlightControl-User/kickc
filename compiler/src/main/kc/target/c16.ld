// Commodore 16 executable PRG file for an unexpanded machine
.file [name="%O", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$1001]
.segmentdef Code [start=%P, max=$3fff]
.segmentdef Data [startAfter="Code", max=$3fff]
.segment Basic
:BasicUpstart(%E)
