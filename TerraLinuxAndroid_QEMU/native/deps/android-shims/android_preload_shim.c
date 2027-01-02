#define _GNU_SOURCE
#include <sys/types.h>
#include <sys/syscall.h>
#include <fcntl.h>
#include <unistd.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <errno.h>
#include <mntent.h>
#include <grp.h>
#include <langinfo.h>
#include <pthread.h>

struct my_in6_addr { unsigned char s6_addr[16]; };
const struct my_in6_addr in6addr_any = {{0}};
const struct my_in6_addr in6addr_loopback = {{0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1}};

ssize_t getrandom(void *buf, size_t buflen, unsigned int flags) {
    int fd = open("/dev/urandom", O_RDONLY | O_CLOEXEC);
    if (fd < 0) return -1;
    ssize_t r = read(fd, buf, buflen);
    close(fd);
    return r;
}

int memfd_create(const char *name, unsigned int flags) {
    int fd = -1;
#ifdef __NR_memfd_create
    fd = syscall(__NR_memfd_create, name, flags);
    if (fd >= 0) return fd;
#endif
    char path[256];
    snprintf(path, sizeof(path), "/data/local/tmp/.memfd_%d_%s", getpid(), name ? name : "anon");
    fd = open(path, O_RDWR | O_CREAT | O_EXCL | O_CLOEXEC, 0600);
    if (fd >= 0) unlink(path);
    return fd;
}

char *hasmntopt(const struct mntent *mnt, const char *opt) {
    if (!mnt || !mnt->mnt_opts || !opt) return NULL;
    return strstr(mnt->mnt_opts, opt);
}

int getgrgid_r(gid_t gid, struct group *grp, char *buf, size_t buflen, struct group **result) {
    if (result) *result = NULL;
    return ENOENT;
}

char *nl_langinfo(nl_item item) {
    if (item == CODESET) return "UTF-8";
    return "";
}

int pthread_getname_np(pthread_t thread, char *name, size_t len) {
    if (name && len > 0) strncpy(name, "qemu", len - 1);
    return 0;
}

int pthread_attr_setinheritsched(pthread_attr_t *attr, int inheritsched) {
    return 0;
}

typedef void *iconv_t;
iconv_t iconv_open(const char *tocode, const char *fromcode) {
    errno = EINVAL;
    return (iconv_t)-1;
}
size_t iconv(iconv_t cd, char **inbuf, size_t *inbytesleft, char **outbuf, size_t *outbytesleft) {
    errno = EINVAL;
    return (size_t)-1;
}
int iconv_close(iconv_t cd) {
    return 0;
}

int posix_spawn_file_actions_init(void *fa) { return 0; }
int posix_spawn_file_actions_destroy(void *fa) { return 0; }
int posix_spawn_file_actions_addclose(void *fa, int fd) { return 0; }
int posix_spawn_file_actions_adddup2(void *fa, int fd, int newfd) { return 0; }
int posix_spawnattr_init(void *attr) { return 0; }
int posix_spawnattr_destroy(void *attr) { return 0; }
int posix_spawnattr_setflags(void *attr, short flags) { return 0; }
int posix_spawnattr_setsigdefault(void *attr, const void *sigmask) { return 0; }
int posix_spawn(pid_t *pid, const char *path, const void *fa, const void *attrp, char *const argv[], char *const envp[]) {
    errno = ENOSYS;
    return -1;
}
int posix_spawnp(pid_t *pid, const char *file, const void *fa, const void *attrp, char *const argv[], char *const envp[]) {
    errno = ENOSYS;
    return -1;
}

