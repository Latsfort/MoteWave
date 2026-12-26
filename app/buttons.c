// Android arm64. The caller passes only the verified Nintendo Wii Remote button fd.
extern int ioctl(int, unsigned long, ...);
__attribute__((visibility("default")))
int Java_fr_thor_wiilien_Bridge_readIr(void *env, void *cls, int fd, int axis) {
    int data[6] = {0};
    if (axis<0 || axis>7) return 1023;
    return ioctl(fd,0x80184550UL+axis,data)==0 ? data[0] : 1023;
}
__attribute__((visibility("default")))
int Java_fr_thor_wiilien_Bridge_exclusive(void *env, void *cls, int fd, int enabled) {
    // EVIOCGRAB = _IOW('E', 0x90, int). The kernel also releases on close.
    return ioctl(fd, 0x40044590UL, (unsigned long)(enabled != 0));
}
