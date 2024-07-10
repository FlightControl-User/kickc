# Makefile to compile test1-export-2-functions
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="test1-export-2-functions.m"

-D__MEM_STACKCALL__

../test1-export-2-functions.c
../calc-lib.c
