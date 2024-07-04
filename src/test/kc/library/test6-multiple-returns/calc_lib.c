#pragma encoding(screencode_mixed)
#pragma var_model(zp)

#pragma lib_configure
#pragma calling(__varcall)
#pragma lib_export(plus, min, check)
#pragma calling(__phicall)

char plus(char a, char b) {
    return a+b;
}

char min(char a, char b) {
    return a-b;
}

char check(char a, char b, char r) {
    if(a<r) {
        return a+r;
    } else {
        if(b<r) {
            return b+r;
        } else {
            if(a<b) {
                return r;
            } else {
                return a+b;
            }
        }
    }
}
