#pragma encoding(screencode_mixed)
//#pragma zp_reserve(0x00..0x16)

#ifdef __MEM_STACKCALL__
    #pragma var_model(mem)
    #pragma calling(__stackcall)
#endif

#ifdef __MEM_VARCALL__
    #pragma var_model(mem)
    #pragma calling(__varcall)
#endif

#ifdef __ZP_STACKCALL__
    #pragma var_model(zp)
    #pragma calling(__stackcall)
#endif

#ifdef __ZP_VARCALL__
    #pragma var_model(zp)
    #pragma calling(__varcall)
#endif
