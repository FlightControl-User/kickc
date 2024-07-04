#pragma encoding(screencode_mixed)
#pragma var_model(zp)


 #include <global_lib.p>

__export char r = 5; // Ensure that r does not get deleted by the optimizer by exporting it.

void main() {
    r = global1d[1];
}