import sys
import gdb

# Update module path.
dir_ = '/home/terralinux/TerraLinuxAndroid_QEMU/native/deps/glib-2.84.4/install-android-arm64/share/glib-2.0/gdb'
if not dir_ in sys.path:
    sys.path.insert(0, dir_)

from gobject_gdb import register
register (gdb.current_objfile ())
