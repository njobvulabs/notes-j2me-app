# J2ME Target Contract — Tecno T455 (OpenCode Bootstrap)

You are building Java ME (J2ME) MIDlets strictly for a **Tecno T455** feature phone, developed on **Arch Linux**.

## Environment & Toolchain Rules
- **Build command:** Always compile and verify by running `./build.sh`—never call `javac` or `jar` directly.
- **Do NOT alter global Java/JDK 17.** Keep system `java` / `JAVA_HOME` untouched for Android work.
- **Compiler & packager:** `./build.sh` handles JDK 8 invocation via `/usr/lib/jvm/java-8-openjdk/bin/javac` and `/usr/lib/jvm/java-8-openjdk/bin/jar`.
- **Bytecode target:** Compile with `-source 1.3 -target 1.1` against `CLDC-1.1` and `MIDP-2.0` stub jars (`-bootclasspath`). Never import Java SE (`java.awt`, `javax.swing`, `java.nio`, `java.util.stream`, etc.).
- **Preverification & shrinking:** Use **ProGuard** (`-microedition`, keep all `MIDlet` subclasses) to produce the final `.jar`, then generate a matching `.jad` with exact `MIDlet-Jar-Size` in bytes.

## Language & API Constraints (Java 1.3 / CLDC 1.1 / MIDP 2.0)
- No generics, no enhanced `for`-each loops, no lambdas, no autoboxing, no `StringBuilder` (use `StringBuffer`), no `java.util.List`/`Map` (use `Vector`/`Hashtable` or arrays).
- Prefer core `javax.microedition.lcdui.*` (`Display`, `Form`, `List`, `TextBox`, `Canvas`, `Graphics`, `Command`) and `javax.microedition.rms.RecordStore` for persistence.
- Avoid optional JSRs (JSR-75 file access, JSR-82 Bluetooth, MMAPI extras) unless explicitly requested and guarded as experimental.

## Tecno T455 Constraints
- Assume keypad-only navigation (D-pad / `KEY_NUM*`, left/right soft keys, `FIRE`); do not depend on touch events.
- Keep packaged `.jar` small (target < 100–250 KB where practical), use compact indexed/low-color PNGs, and avoid heavy offscreen buffers or floating-point loops.
- Every deliverable must include: `src/*.java`, `MANIFEST.MF`, `proguard.cfg`, `build.sh` (or `Makefile`), and clear SD-card install notes.

## First Action Before Coding
1. Confirm the project directory layout and check whether `cldcapi11.jar` + `midpapi20.jar` are present (if missing, state exact placement under `lib/` without inventing URLs).
2. Ask me what single app/utility/game I want to build first before writing implementation code.
