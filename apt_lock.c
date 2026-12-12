#include <fcntl.h>
#include <sys/file.h>
#include <unistd.h>
#include <errno.h>
#include <stdio.h>
#include <sys/stat.h>
#ifndef HOST_TEST
#include <jni.h>
#endif

// Read-only query. Never create, acquire, truncate or remove a package lock.
static int lock_owner(const char *path) {
    int fd = open(path, O_RDONLY | O_CLOEXEC | O_NOFOLLOW | O_NONBLOCK);
    if (fd < 0) return errno == ENOENT ? 0 : -1;
    struct stat s;
    struct flock query = {.l_type=F_WRLCK, .l_whence=SEEK_SET};
    int result = -1;
    if (fstat(fd, &s)==0 && S_ISREG(s.st_mode) && fcntl(fd,F_GETLK,&query)==0)
        result = query.l_type==F_UNLCK ? 0 : (query.l_pid>0 ? query.l_pid : -1);
    close(fd);
    return result;
}
// The app's own tools.lock uses flock, unlike the fcntl locks above.
static int tools_busy(const char *path) {
    int fd=open(path,O_RDONLY|O_CLOEXEC|O_NOFOLLOW|O_NONBLOCK);
    if(fd<0) return errno==ENOENT?0:-1;
    struct stat s;
    int result=-1;
    if(fstat(fd,&s)==0 && S_ISREG(s.st_mode)){
        if(flock(fd,LOCK_SH|LOCK_NB)==0) result=0;
        else if(errno==EWOULDBLOCK)result=1;
    }
    close(fd);
    return result;
}
#ifdef HOST_TEST
int main(int argc,char **argv) {
    if (argc==3){printf("%d\n",tools_busy(argv[1]));return 0;}
    if (argc!=2) return 2;
    printf("%d\n",lock_owner(argv[1]));
}
#else
JNIEXPORT jint JNICALL Java_com_ivry37_Main_lockOwner(JNIEnv *env,jclass cls,jint index) {
    (void)env; (void)cls;
#define VAR "/data/data/com.ivry37/files/ivory/noble/var/"
    static const char *const paths[] = {
        VAR "lib/dpkg/lock-frontend", VAR "lib/dpkg/lock",
        VAR "lib/apt/lists/lock", VAR "cache/apt/archives/lock"
    };
    if(index==4)return tools_busy("/data/data/com.ivry37/files/ivory/tools.lock");
    if (index<0 || (size_t)index >= sizeof(paths)/sizeof(paths[0])) return -1;
    return lock_owner(paths[index]);
}
#endif
