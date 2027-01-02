extern double strtod(const char *nptr, char **endptr);

double strtod_l(const char *nptr, char **endptr, void *loc) {
    return strtod(nptr, endptr);
}
