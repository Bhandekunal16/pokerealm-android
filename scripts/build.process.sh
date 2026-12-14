#!/usr/bin/env bash
set -e

cd "$(dirname "$0")/.."

echo "creating Build..."

echo "cleaning for build!"
./gradlew clean

if [[ "$1" == "debug" ]]; then
    echo "creating Debug Build..."
    ./gradlew :app:assembleDebug --console=plain
else
    echo "creating release Build..."
    ./gradlew :app:assembleRelease --console=plain
fi