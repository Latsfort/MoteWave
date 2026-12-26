import os,subprocess as sp
from pathlib import Path
os.chdir(Path(__file__).parent)
os.environ['ZIG_GLOBAL_CACHE_DIR']=str(Path('zigcache').absolute())
os.environ['ZIG_LOCAL_CACHE_DIR']=str(Path('ziglocal').absolute())
cc=[os.environ.get('ZIG_EXE','zigpkg/ziglang/zig.exe'),'cc','-target','aarch64-linux-gnu','-shared','-fPIC','-O2','-nostdlib','-fno-stack-protector','-Wl,-z,max-page-size=16384']
# Link-only declaration library. Android supplies libc.so at runtime.
Path('linkonly.c').write_text('int ioctl(int f,unsigned long n,...){return -1;}')
sp.run(cc+['linkonly.c','-Wl,-soname,libc.so','-o','linkonly.so'],check=True)
sp.run(cc+['-s','buttons.c','linkonly.so','-Wl,-soname,libwiibuttons.so','-o','libwiibuttons.so'],check=True)
