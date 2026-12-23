# Makefile to compile test5-reuse3
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="test5-reuse3.m"

-D__MEM_STACKCALL__

../test5-reuse3.c
../calc-lib.c
