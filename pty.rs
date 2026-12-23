#![cfg_attr(not(test), no_std)]
type Str = *const u8;
extern "C" {
    fn open(path: Str, flags: i32, ...) -> i32;
    fn close(fd: i32) -> i32;
    fn ioctl(fd: i32, req: i32, ...) -> i32;
    fn ptsname_r(fd: i32, out: *mut u8, len: usize) -> i32;
    fn sigprocmask(how: i32, set: *const u64, old: *mut u64) -> i32;
    fn fork() -> i32;
    fn setsid() -> i32;
    fn dup2(fd: i32, to: i32) -> i32;
    fn chdir(path: Str) -> i32;
    fn execve(path: Str, args: *const Str, env: *const Str) -> i32;
    fn _exit(code: i32) -> !;
    #[cfg_attr(all(test, target_os = "linux"), link_name = "__errno_location")]
    fn __errno() -> *mut i32;
    fn waitpid(pid: i32, status: *mut i32, flags: i32) -> i32;
}
#[cfg(not(test))]
#[panic_handler]
fn panic(_: &core::panic::PanicInfo) -> ! {
    unsafe { _exit(125) }
}
macro_rules! s {
    ($x:literal) => {
        concat!($x, "\0").as_ptr()
    };
}
#[no_mangle]
pub unsafe extern "C" fn Java_com_ivry37_Main_resize(_: usize, _: usize, fd: i32, c: i32, r: i32) {
    let size = [r as u16, c as u16, 0, 0];
    ioctl(fd, 0x5414, size.as_ptr());
}
#[no_mangle]
pub unsafe extern "C" fn Java_com_ivry37_Main_reap(_: usize, _: usize, pid: i32) -> i32 {
    let mut status = 0;
    loop {
        let result = waitpid(pid, &mut status, 0);
        if result == pid { break; }
        let errno = *__errno();
        if result >= 0 || errno != 4 { return -errno; } // EINTR
    }
    if status & 127 != 0 {
        128 + (status & 127)
    } else {
        status >> 8
    }
}
#[no_mangle]
pub unsafe extern "C" fn Java_com_ivry37_Main_start(
    _: usize,
    _: usize,
    c: i32,
    r: i32,
    tools: u8,
) -> i64 {
    let fd = open(s!("/dev/ptmx"), 0x80102);
    if fd < 0 {
        return -1;
    }
    let mut name = [0u8; 128];
    let unlock = 0i32;
    if ioctl(fd, 0x40045431, &unlock as *const i32) < 0
        || ptsname_r(fd, name.as_mut_ptr(), 128) != 0
    {
        close(fd);
        return -2;
    }
    Java_com_ivry37_Main_resize(0, 0, fd, c, r);
    let path = s!("/data/data/com.ivry37/files/usr/bin/bash");
    let null = core::ptr::null();
    let args = if tools != 0 {
        [
            path,
            s!("-c"),
            s!("ubuntu --tools; exec bash --login -i"),
            null,
        ]
    } else {
        // A fresh PTY enters Ubuntu once. On exit or failure keep a recovery shell.
        [path, s!("-c"), s!("ubuntu; exec bash --login -i"), null]
    };
    let env = [
        s!("HOME=/data/data/com.ivry37/files/home"),
        s!("PREFIX=/data/data/com.ivry37/files/usr"),
        s!("PATH=/data/data/com.ivry37/files/usr/bin"),
        s!("TMPDIR=/data/data/com.ivry37/files/usr/tmp"),
        s!("SHELL=/data/data/com.ivry37/files/usr/bin/bash"),
        s!("TERM=xterm-256color"),
        s!("COLORTERM=truecolor"),
        s!("LANG=en_US.UTF-8"),
        s!("ANDROID_ROOT=/system"),
        s!("ANDROID_DATA=/data"),
        s!("LD_PRELOAD=/data/data/com.ivry37/files/usr/lib/libtermux-exec.so"),
        null,
    ];
    let pid = fork();
    if pid < 0 {
        close(fd);
        return -3;
    }
    if pid == 0 {
        close(fd);
        sigprocmask(2, &0u64, core::ptr::null_mut());
        if setsid() < 0 {
            _exit(126)
        }
        let slave = open(name.as_ptr(), 2);
        if slave < 0 {
            _exit(126)
        }
        for i in 0..3 {
            if dup2(slave, i) < 0 { _exit(126) }
        }
        if slave > 2 {
            close(slave);
        }
        if chdir(s!("/data/data/com.ivry37/files/home")) < 0 { _exit(126) }
        execve(path, args.as_ptr(), env.as_ptr());
        _exit(127)
    }
    ((pid as i64) << 32) | fd as i64
}

#[cfg(test)]
mod tests {
    use super::*;
    #[test]
    fn reaps_child_and_preserves_exit_code() {
        let child = std::process::Command::new("sh").args(["-c", "exit 37"]).spawn().unwrap();
        let pid = child.id() as i32;
        unsafe {
            assert_eq!(Java_com_ivry37_Main_reap(0, 0, pid), 37);
            assert!(Java_com_ivry37_Main_reap(0, 0, pid) < 0);
        }
    }
}
