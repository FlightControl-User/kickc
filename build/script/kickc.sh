#!/usr/bin/env bash
set -e
export KICKC_HOME="$(cd "$(dirname "$0")/.." && pwd)"
export KICKC_STDINCLUDE="$KICKC_HOME/include"
export KICKC_STDLIB="$KICKC_HOME/lib"
export KICKC_FRAGMENT_HOME="$KICKC_HOME/fragment"
export KICKC_PLATFORM="$KICKC_HOME/target"

# CI replaces the compiler version with the release tag.
KICKC_JAR=
for jar in "$KICKC_HOME"/jar/KickC-Compiler-*.jar; do
    [[ -f "$jar" ]] || continue
    export KICKC_JAR="$jar"
    break
done
if [[ -z "$KICKC_JAR" ]]; then
    echo "Missing compiler JAR in $KICKC_HOME/jar" >&2
    exit 1
fi

args=()
while (( $# )); do
    case "$1" in
        -F|--fragmentdir) KICKC_FRAGMENT_HOME="$2"; shift 2 ;;
        *) args+=("$1"); shift ;;
    esac
done
exec java -jar "$KICKC_JAR" -F "$KICKC_FRAGMENT_HOME" "${args[@]}" \
    -I "$KICKC_STDINCLUDE" -L "$KICKC_STDLIB" -P "$KICKC_PLATFORM"
