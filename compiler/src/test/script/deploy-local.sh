#!/usr/bin/env bash
# Builds and deploys a local version of KickC
set -e
project_dir="$(cd "$(dirname "$0")/../../../.." && pwd)"
export C64_HOME="$(dirname "$project_dir")"
install_dir="$C64_HOME/kickc_local"
if [[ "$project_dir" == "$install_dir" || -L "$install_dir" ]]; then
    echo "Refusing to overwrite the checkout or a symlink at $install_dir" >&2
    exit 1
fi
pushd "$project_dir"
mvn package -DskipTests
popd
mkdir -p "$install_dir"
shopt -s nullglob
previous=("$install_dir"/*)
if (( ${#previous[@]} )); then
    rm -r -- "${previous[@]}"
fi
unzip -d "$install_dir" "$project_dir/build/target/kickc-release.zip"
mv "$install_dir"/kickc/* "$install_dir/"
rmdir "$install_dir/kickc"
