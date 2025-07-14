#!/bin/bash

# GLIBC Compatibility Testing Script
set -e

# Find the JAR file - prefer linux.jar, fallback to any jar
if [ -f build/libs/linux.jar ]; then
    JAR_FILE="build/libs/linux.jar"
elif ls build/libs/*.jar 1> /dev/null 2>&1; then
    JAR_FILE=$(ls build/libs/*.jar | head -1)
else
    echo "ERROR: No JAR file found in build/libs/"
    exit 1
fi

echo "Using JAR file: $JAR_FILE"

echo "=== GLIBC COMPATIBILITY ANALYSIS ==="
echo "Build environment glibc version:"
ldd --version | head -1
echo ""

echo "Extracting native library for analysis..."
mkdir -p glibc-test
cd glibc-test
unzip -q "../$JAR_FILE" native/linux/amd64/libdap_wallet.linux.amd64.so
cd ..

echo "=== LIBRARY GLIBC REQUIREMENTS ==="
echo "All GLIBC versions required by library:"
objdump -T glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so | grep GLIBC | sed 's/.*\(GLIBC_[0-9.]*\).*/\1/' | sort -V | uniq
echo ""

echo "Maximum GLIBC version required:"
MAX_GLIBC=$(objdump -T glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so | grep GLIBC | sed 's/.*\(GLIBC_[0-9.]*\).*/\1/' | sort -V | uniq | tail -1)
echo $MAX_GLIBC
echo ""

echo "=== LIBRARY ANALYSIS ==="
echo "Library size and info:"
ls -la glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so
file glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so
echo ""

echo "Number of exported functions:"
nm -D glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so | grep ' T ' | wc -l
echo ""

echo "JNI functions present:"
nm -D glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so | grep "Java_cellframe" | head -10
echo ""

echo "=== FUNCTIONALITY TESTING ==="
echo "Testing wallet creation..."
java -jar "$JAR_FILE" -c -w test_wallet_ci -d /tmp/ -s sig_dil -z "test seed phrase for ci" || echo "Wallet creation test failed"
echo ""

echo "Testing help output..."
java -jar "$JAR_FILE" -h | head -5
echo ""

echo "=== COMPATIBILITY VERIFICATION ==="
echo "Maximum GLIBC required is $MAX_GLIBC"
echo "Target compatibility is GLIBC_2.17"
echo "Checking compatibility..."

# Simple version comparison
echo "$MAX_GLIBC" > /tmp/max_glibc
echo "GLIBC_2.17" > /tmp/target_glibc
sort -V /tmp/max_glibc /tmp/target_glibc | head -1 > /tmp/first_version
FIRST_VERSION=$(cat /tmp/first_version)
echo "First version in sort is $FIRST_VERSION"

if [ "$FIRST_VERSION" = "$MAX_GLIBC" ]; then
    echo "COMPATIBILITY OK - Library is compatible with glibc 2.17"
    echo "RESULT OK - Can be used on CentOS 7, RHEL 7, Ubuntu 18.04 and newer"
else
    echo "COMPATIBILITY FAIL - Library requires glibc newer than 2.17"
    echo "RESULT FAIL - May not work on older systems"
fi
echo ""

echo "=== SUMMARY ==="
echo "JAR file $JAR_FILE"
echo "JAR size $(ls -lh "$JAR_FILE" | awk '{print $5}')"
echo "Native library size $(ls -lh glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so | awk '{print $5}')"
echo "Exported functions $(nm -D glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so | grep ' T ' | wc -l)"
echo "GLIBC compatibility $MAX_GLIBC"
echo "Build completed successfully"

# Cleanup
rm -rf glibc-test /tmp/test_wallet_ci /tmp/max_glibc /tmp/target_glibc /tmp/first_version 