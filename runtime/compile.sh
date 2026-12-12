set -eu
tar xf talloc.tar.gz
export PATH="$ANDROID_NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin:$PATH"
export CC=aarch64-linux-android26-clang
mkdir -p inc/sys
cat >inc/replace.h <<'HEADER'
#define TALLOC_BUILD_VERSION_MAJOR 2
#define TALLOC_BUILD_VERSION_MINOR 4
#define TALLOC_BUILD_VERSION_RELEASE 2
#define HAVE_CONSTRUCTOR_ATTRIBUTE 1
#define HAVE_VA_COPY 1
#define MIN(a,b) ((a)<(b)?(a):(b))
#define HAVE_SYS_AUXV_H 1
#define HAVE_GETAUXVAL 1
#define HAVE_STRNLEN 1
#include <stdlib.h>
#include <stdint.h>
#include <stdbool.h>
#include <stddef.h>
#include <string.h>
#include <stdio.h>
#include <errno.h>
#include <limits.h>
#include <unistd.h>
#include <stdarg.h>
#include <sys/types.h>
#include <sys/time.h>
#include <sys/stat.h>
#include <fcntl.h>
#include <assert.h>
HEADER
cp talloc-2.4.2/talloc.h inc/
cp libandroid-shmem/shm.h inc/sys/
$CC -fPIC -O2 -Iinc -c talloc-2.4.2/talloc.c -o talloc.o
llvm-ar rcs libtalloc.a talloc.o
$CC -fPIC -O2 -D_PATH_TMP=\"/data/data/com.ivry37/files/usr/tmp/\" -c libandroid-shmem/shmem.c -o shmem.o
llvm-ar rcs libandroid-shmem.a shmem.o
export CPPFLAGS="-I$PWD/inc -DARG_MAX=131072 -DVERSION=\\\"5.1.107.105\\\""
export LDFLAGS="-L$PWD -Wl,-z,max-page-size=16384 -landroid -llog"
export PROOT_UNBUNDLE_LOADER=/data/data/com.ivry37/files/usr/libexec/ivory
make -C proot/src -j4 PROOT_WITH_LIBANDROID_SHMEM=true HAS_LOADER_32BIT= proot
