# Makefile to compile test3-different-types
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="test3-different-types.m"

-D__MEM_STACKCALL__

../test3-different-types.c
../calc-lib.c
