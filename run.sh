#!/bin/sh
set -eu

root=$(CDPATH= cd -- "$(dirname -- "$0")" && pwd)
source_dir="$root/src"
build_dir="$root/build"
antlr_version=4.13.2
antlr_file="antlr4-$antlr_version-complete.jar"
antlr_url="https://repo.maven.apache.org/maven2/org/antlr/antlr4/$antlr_version/$antlr_file"
antlr_sha256=eae2dfa119a64327444672aff63e9ec35a20180dc5b8090b7a6ab85125df4d76
antlr="$build_dir/$antlr_file"
program="$build_dir/config.jar"

build() {
    mkdir -p "$build_dir"
    staging=$(mktemp -d "$build_dir/tmp.XXXXXXXX")
    trap 'rm -rf "$staging"' EXIT

    if [ ! -f "$antlr" ]; then
        curl --fail --silent --show-error --location "$antlr_url" --output "$staging/$antlr_file"
        (
            cd "$staging"
            printf '%s  %s\n' "$antlr_sha256" "$antlr_file" | shasum -a 256 -c - >&2
        )
        mv -f "$staging/$antlr_file" "$antlr"
    fi

    mkdir -p "$staging/generated" "$staging/classes"
    java -jar "$antlr" -Dlanguage=Java -visitor -no-listener -package config \
        -o "$staging/generated" "$source_dir/Config.g4"
    javac --release 17 -encoding UTF-8 -cp "$antlr" -d "$staging/classes" \
        "$source_dir/"*.java "$staging/generated/"*.java
    jar --create --file "$staging/config.jar" -C "$staging/classes" .
    mv -f "$staging/config.jar" "$program"
}

prepare() {
    if [ ! -f "$program" ] || [ ! -f "$antlr" ] || [ -n "$(find "$source_dir" -newer "$program" -print)" ]; then
        build
    fi
}

case "$#:${1-}" in
    0:)
        prepare
        java -cp "$program:$antlr" config.Main
        ;;
    1:build)
        build
        ;;
    1:test)
        prepare
        sh "$root/tests/run.sh" "$program:$antlr"
        ;;
    *)
        printf 'Использование: %s [build|test]\n' "$0" >&2
        exit 2
        ;;
esac
