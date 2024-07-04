#pragma encoding(screencode_mixed)
#pragma var_model(local_zp)

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(get_x)
#pragma calling(__phicall)

struct data {
    char x1;
    char x2;
    char x3;
};


char get_x(char i) {

    struct data x = {0,1,2};

    return ((char*)(&x))[i];
}

