#!/usr/bin/env bash
set -euo pipefail

# --- Project defaults (override via env vars or project.env) ---
PROJECT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
if [ -f "$PROJECT_DIR/project.env" ]; then
  # shellcheck disable=SC1091
  source "$PROJECT_DIR/project.env"
fi

APP_NAME="${APP_NAME:-$(basename "$PROJECT_DIR")}"
MIDLET_CLASS="${MIDLET_CLASS:-MainMidlet}"
VENDOR="${VENDOR:-NjobvuLabs}"
VERSION="${VERSION:-1.0.0}"
ICON_PATH="${ICON_PATH:-/icon.png}"
SOURCE_LEVEL="${SOURCE_LEVEL:-1.3}"
TARGET_LEVEL="${TARGET_LEVEL:-1.1}"

# --- Pin JDK 8 strictly for this build (never modifies global JAVA_HOME) ---
JDK8_HOME="${JDK8_HOME:-/usr/lib/jvm/java-8-openjdk}"
JAVAC="$JDK8_HOME/bin/javac"
JAR="$JDK8_HOME/bin/jar"

if [ ! -x "$JAVAC" ] || [ ! -x "$JAR" ]; then
  echo "Error: JDK 8 not found at $JDK8_HOME. Install jdk8-openjdk first." >&2
  exit 1
fi

LIB_DIR="$PROJECT_DIR/lib"
CLDC_JAR="$LIB_DIR/cldcapi11.jar"
MIDP_JAR="$LIB_DIR/midpapi20.jar"

if [ ! -f "$CLDC_JAR" ] || [ ! -f "$MIDP_JAR" ]; then
  echo "Error: Missing J2ME stubs in $LIB_DIR (expected cldcapi11.jar and midpapi20.jar)." >&2
  exit 1
fi

SRC_DIR="$PROJECT_DIR/src"
RES_DIR="$PROJECT_DIR/res"
BUILD_DIR="$PROJECT_DIR/build"
CLASSES_DIR="$BUILD_DIR/classes"
DIST_DIR="$PROJECT_DIR/dist"
RAW_JAR="$BUILD_DIR/${APP_NAME}-raw.jar"
FINAL_JAR="$DIST_DIR/${APP_NAME}.jar"
FINAL_JAD="$DIST_DIR/${APP_NAME}.jad"
MANIFEST_FILE="$PROJECT_DIR/MANIFEST.MF"
PROGUARD_CFG="$PROJECT_DIR/proguard.cfg"

# Clean previous build outputs
rm -rf "$CLASSES_DIR" "$DIST_DIR"
mkdir -p "$CLASSES_DIR" "$DIST_DIR"

# Collect .java sources
mapfile -t JAVA_FILES < <(find "$SRC_DIR" -type f -name '*.java' | sort)
if [ "${#JAVA_FILES[@]}" -eq 0 ]; then
  echo "Error: No .java files found under $SRC_DIR" >&2
  exit 1
fi

# 1. Compile with JDK 8 against CLDC 1.1 + MIDP 2.0 stubs
"$JAVAC" \
  -source "$SOURCE_LEVEL" \
  -target "$TARGET_LEVEL" \
  -bootclasspath "$CLDC_JAR:$MIDP_JAR" \
  -d "$CLASSES_DIR" \
  "${JAVA_FILES[@]}"

# Copy resources (icons, sprites, data) if res/ exists
if [ -d "$RES_DIR" ]; then
  cp -r "$RES_DIR/." "$CLASSES_DIR/"
fi

# Generate MANIFEST.MF if not present
if [ ! -f "$MANIFEST_FILE" ]; then
  cat > "$MANIFEST_FILE" <<EOF
MIDlet-Name: ${APP_NAME}
MIDlet-Version: ${VERSION}
MIDlet-Vendor: ${VENDOR}
MIDlet-1: ${APP_NAME}, ${ICON_PATH}, ${MIDLET_CLASS}
MicroEdition-Profile: MIDP-2.0
MicroEdition-Configuration: CLDC-1.1
EOF
fi

# 2. Package raw JAR
"$JAR" cfm "$RAW_JAR" "$MANIFEST_FILE" -C "$CLASSES_DIR" .

# 3. Shrink, obfuscate & preverify with ProGuard (using JDK 8 runtime)
if [ ! -f "$PROGUARD_CFG" ]; then
  echo "Error: Missing $PROGUARD_CFG" >&2
  exit 1
fi

PROGUARD_CMD=()
if command -v proguard >/dev/null 2>&1; then
  PROGUARD_CMD=(proguard)
elif [ -f /usr/share/proguard/lib/proguard.jar ]; then
  PROGUARD_CMD=("$JDK8_HOME/bin/java" -jar /usr/share/proguard/lib/proguard.jar)
else
  echo "Error: ProGuard executable or /usr/share/proguard/lib/proguard.jar not found." >&2
  exit 1
fi

JAVA_HOME="$JDK8_HOME" PATH="$JDK8_HOME/bin:$PATH" \
  "${PROGUARD_CMD[@]}" "@$PROGUARD_CFG" \
  -injars "$RAW_JAR" \
  -outjars "$FINAL_JAR" \
  -libraryjars "$CLDC_JAR" \
  -libraryjars "$MIDP_JAR"

if [ ! -f "$FINAL_JAR" ]; then
  echo "Error: ProGuard did not produce $FINAL_JAR" >&2
  exit 1
fi

# 4. Generate matching .jad with exact byte size
JAR_SIZE="$(wc -c < "$FINAL_JAR" | tr -d '[:space:]')"
{
  grep -v '^MIDlet-Jar-URL:' "$MANIFEST_FILE" | grep -v '^MIDlet-Jar-Size:' || true
  printf 'MIDlet-Jar-URL: %s.jar\n' "$APP_NAME"
  printf 'MIDlet-Jar-Size: %s\n' "$JAR_SIZE"
} > "$FINAL_JAD"

echo "Built: $FINAL_JAR ($JAR_SIZE bytes)"
echo "Built: $FINAL_JAD"
