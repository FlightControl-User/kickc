# Makefile to compile test2-internal-function
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="test2-internal-function.m"

-D__MEM_STACKCALL__

../test2-internal-function.c
../calc-lib.c
