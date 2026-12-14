#!/bin/bash

if [[ "$1" == "debug" ]]; then
    echo "Generating Debug Keystore..."

    keytool -genkeypair \
        -v \
        -keystore ../debug.keystore \
        -storepass android \
        -alias androiddebugkey \
        -keypass android \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=Android Debug,O=Android,C=US"

else
    echo "Generating Release Keystore..."

    keytool -genkeypair \
        -v \
        -keystore ../release.keystore \
        -storepass android \
        -alias androidreleasekey \
        -keypass android \
        -keyalg RSA \
        -keysize 2048 \
        -validity 10000 \
        -dname "CN=Android Release,O=Android,C=US"
fi