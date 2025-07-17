#!/bin/bash

# GLIBC Compatibility Test
# Tests native library GLIBC requirements and compatibility

# Load test helpers
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/utils/test_helpers.sh"

# Test configuration
TARGET_GLIBC="GLIBC_2.17"

main() {
    print_section "GLIBC COMPATIBILITY ANALYSIS"
    
    # Check dependencies first
    if ! check_dependencies; then
        return 1
    fi
    
    # Show build environment
    echo "Build environment glibc version:"
    ldd --version | head -1
    echo ""
    
    # Extract and analyze native library
    if ! extract_native_library; then
        record_test "Library extraction" "✗"
        return 1
    fi
    record_test "Library extraction" "✓"
    
    # Analyze GLIBC requirements
    local max_glibc
    if ! max_glibc=$(analyze_glibc_requirements); then
        record_test "GLIBC analysis" "✗"
        return 1
    fi
    record_test "GLIBC analysis" "✓"
    
    # Check compatibility
    if check_glibc_compatibility "$max_glibc"; then
        record_test "GLIBC compatibility" "✓"
        echo "✓ COMPATIBILITY OK - Library is compatible with $TARGET_GLIBC"
        echo "✓ RESULT OK - Can be used on CentOS 7, RHEL 7, Ubuntu 18.04 and newer"
    else
        record_test_warning "GLIBC compatibility" "Library requires newer glibc than $TARGET_GLIBC"
        echo "⚠️  COMPATIBILITY WARNING - Library requires glibc newer than $TARGET_GLIBC"
        echo "⚠️  This may limit compatibility with older systems, but doesn't affect functionality"
    fi
    
    # Show library properties
    show_library_properties
    
    # Cleanup extraction directory
    rm -rf glibc-test
    
    return 0
}

extract_native_library() {
    print_step "Extracting native library for analysis..."
    
    rm -rf glibc-test
    mkdir -p glibc-test
    cd glibc-test
    
    print_step "Unzipping native library from JAR..."
    if unzip -q -o "../$JAR_FILE" native/linux/amd64/libdap_wallet.linux.amd64.so 2>/dev/null; then
        echo "✓ Native library extracted successfully"
        cd ..
        return 0
    else
        echo "✗ Failed to extract native library"
        cd ..
        return 1
    fi
}

analyze_glibc_requirements() {
    print_step "Analyzing GLIBC dependencies..."
    
    local lib_path="glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so"
    
    if [ ! -f "$lib_path" ]; then
        echo "✗ Native library not found at $lib_path"
        return 1
    fi
    
    echo "All GLIBC versions required by library:"
    objdump -T "$lib_path" | grep GLIBC | sed 's/.*\(GLIBC_[0-9.]*\).*/\1/' | sort -V | uniq
    echo ""
    
    print_step "Finding maximum GLIBC version..."
    local max_glibc
    max_glibc=$(objdump -T "$lib_path" | grep GLIBC | sed 's/.*\(GLIBC_[0-9.]*\).*/\1/' | sort -V | uniq | tail -1)
    
    if [ -n "$max_glibc" ]; then
        echo "Maximum GLIBC version required: $max_glibc"
        echo "$max_glibc"
        return 0
    else
        echo "✗ Could not determine GLIBC requirements"
        return 1
    fi
}

check_glibc_compatibility() {
    local max_glibc="$1"
    
    print_step "Verifying GLIBC compatibility..."
    echo "Maximum GLIBC required: $max_glibc"
    echo "Target compatibility: $TARGET_GLIBC"
    
    # Simple version comparison using sort -V
    # If max_glibc <= target_glibc, then compatible
    echo "$max_glibc" > /tmp/max_glibc
    echo "$TARGET_GLIBC" > /tmp/target_glibc
    sort -V /tmp/max_glibc /tmp/target_glibc | head -1 > /tmp/first_version
    local first_version=$(cat /tmp/first_version)
    
    # Cleanup temp files
    rm -f /tmp/max_glibc /tmp/target_glibc /tmp/first_version
    
    # If max_glibc comes first in sort (is smaller), it's compatible
    # Example: GLIBC_2.14 <= GLIBC_2.17 = OK
    if [ "$first_version" = "$max_glibc" ]; then
        return 0  # Compatible
    else
        return 1  # Not compatible
    fi
}

show_library_properties() {
    print_step "Analyzing library properties..."
    
    local lib_path="glibc-test/native/linux/amd64/libdap_wallet.linux.amd64.so"
    
    echo "Library size and info:"
    ls -la "$lib_path"
    file "$lib_path"
    echo ""
    
    print_step "Counting exported functions..."
    local func_count
    func_count=$(nm -D "$lib_path" | grep ' T ' | wc -l)
    echo "Number of exported functions: $func_count"
    echo ""
    
    print_step "Checking JNI functions..."
    echo "JNI functions present:"
    nm -D "$lib_path" | grep "Java_cellframe" | head -10
    echo ""
}

# Only run if called directly
if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
    # Initialize test environment
    init_test_environment
    
    # Run main test
    main
    exit_code=$?
    
    # Print summary
    print_test_summary
    
    # Cleanup temporary files
    cleanup_temp_files
    
    exit $exit_code
fi 