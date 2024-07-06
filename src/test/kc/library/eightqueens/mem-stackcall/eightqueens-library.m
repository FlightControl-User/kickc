# Makefile to compile eightqueens-library
# Compile with:
# java KickC.jar -t=C64 -a -Ouplift=100 -Ocoalesce -v -vinclude -vlink -odir=./.target/c64 -make="eightqueens-library.m"

-D__MEM_STACKCALL__

../eightqueens-library.c
../conio_lib.c
