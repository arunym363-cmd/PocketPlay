# Bundled Runtime Archive (`runtime_bundle.tar.xz`)

Place the prebuilt ARM/Linux compatibility rootfs archive at:
`app/src/main/assets/runtime_bundle.tar.xz`

## Recommended Upstream GitHub Sources
- Container & X11/VirGL Android orchestration: `https://github.com/brunodev85/winlator`
- x86-to-ARM userspace translation: `https://github.com/ptitSeb/box86`
- Unprivileged rootfs execution on Android: `https://github.com/termux/proot`
- Android X11 & VirGL packages: `https://github.com/termux/termux-x11` and `https://github.com/termux/termux-packages`

## Expected Layout Inside `runtime_bundle.tar.xz`
- `bin/proot`
- `bin/virgl_test_server_android`
- `usr/local/bin/box86`
- `usr/local/bin/wine`
- `lib/` (32-bit/64-bit Mesa VirGL + WineD3D shared libraries)
