# Makefile to compile test5-calc-lib.c
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="test5-calc-lib.m"

-D__MEM_STACKCALL__

../calc-lib.c
