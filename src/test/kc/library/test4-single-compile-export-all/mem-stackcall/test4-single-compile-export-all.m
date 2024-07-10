# Makefile to compile test4-single-compile-export-all
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="test4-single-compile-export-all.m"

-D__MEM_STACKCALL__

../calc-lib.c
