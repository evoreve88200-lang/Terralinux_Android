#include "android_shm_shim.h"
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <errno.h>

static void build_shm_path(const char *name, char *buf, size_t size) {
    const char *tmpdir = getenv("TMPDIR");
    if (!tmpdir || !tmpdir[0]) {
        tmpdir = "/data/local/tmp";
    }
    while (*name == '/') {
        name++;
    }
    snprintf(buf, size, "%s/.shm_%s", tmpdir, name);
}

int shm_open(const char *name, int oflag, mode_t mode) {
    char path[512];
    if (!name || !name[0]) {
        errno = EINVAL;
        return -1;
    }
    build_shm_path(name, path, sizeof(path));
    return open(path, oflag | O_CLOEXEC, mode);
}

int shm_unlink(const char *name) {
    char path[512];
    if (!name || !name[0]) {
        errno = EINVAL;
        return -1;
    }
    build_shm_path(name, path, sizeof(path));
    return unlink(path);
}

ssize_t getrandom(void *buf, size_t buflen, unsigned int flags) {
    int fd = open("/dev/urandom", O_RDONLY | O_CLOEXEC);
    if (fd < 0) return -1;
    ssize_t r = read(fd, buf, buflen);
    close(fd);
    return r;
}
