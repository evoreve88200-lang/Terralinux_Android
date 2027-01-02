#ifndef ANDROID_SHM_SHIM_H
#define ANDROID_SHM_SHIM_H

#include <sys/types.h>
#include <fcntl.h>

#ifdef __cplusplus
extern "C" {
#endif

int shm_open(const char *name, int oflag, mode_t mode);
int shm_unlink(const char *name);
ssize_t getrandom(void *buf, size_t buflen, unsigned int flags);

#ifdef __cplusplus
}
#endif

#endif
