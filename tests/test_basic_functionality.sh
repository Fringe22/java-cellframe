#!/bin/bash

# Basic Functionality Test
# Tests help output, version check, and JAR file integrity

# Load test helpers
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/utils/test_helpers.sh"

main() {
    print_section "BASIC FUNCTIONALITY TESTING"
    
    # Test help output
    test_help_output
    
    # Test version check
    test_version_check
    
    # Test JAR integrity
    test_jar_integrity
    
    return 0
}

test_help_output() {
    print_step "Testing help output..."
    
    local cmd="java -jar '$JAR_FILE' -h"
    print_command "$cmd"
    
    local output
    if output=$(java -jar "$JAR_FILE" -h 2>&1); then
        # Check if help contains expected content
        if echo "$output" | grep -q "Usage: SignTool"; then
            record_test "Help output" "✓"
            echo "   Help output preview:"
            echo "$output" | head -5
        else
            record_test "Help output" "✗"
            echo "   Error: Help output doesn't contain expected content"
            echo "   Output: $output"
        fi
    else
        record_test "Help output" "✗"
        echo "   Error: Failed to get help output"
        echo "   Output: $output"
    fi
    echo ""
}

test_version_check() {
    print_step "Testing version check..."
    
    local cmd="java -jar '$JAR_FILE' --version"
    print_command "$cmd"
    
    local output
    if output=$(java -jar "$JAR_FILE" --version 2>&1); then
        # Check if version is returned
        if [ -n "$output" ]; then
            record_test "Version check" "✓"
            echo "   Version output: $output"
        else
            record_test "Version check" "✗"
            echo "   Error: Empty version output"
        fi
    else
        record_test "Version check" "✗"
        echo "   Error: Failed to get version"
        echo "   Output: $output"
    fi
    echo ""
}

test_jar_integrity() {
    print_step "Testing JAR file integrity..."
    
    # Check JAR file exists and is readable
    if [ ! -f "$JAR_FILE" ]; then
        record_test "JAR file integrity" "✗"
        echo "   Error: JAR file not found: $JAR_FILE"
        return 1
    fi
    
    # Check JAR file size
    local jar_size
    jar_size=$(get_file_size "$JAR_FILE")
    if [ "$jar_size" -eq 0 ]; then
        record_test "JAR file integrity" "✗"
        echo "   Error: JAR file is empty"
        return 1
    fi
    
    # Check JAR can be opened
    if jar tf "$JAR_FILE" > /dev/null 2>&1; then
        record_test "JAR file integrity" "✓"
        echo "   JAR file size: $(ls -lh "$JAR_FILE" | awk '{print $5}')"
        echo "   JAR entries count: $(jar tf "$JAR_FILE" | wc -l)"
        
        # Check for native libraries
        local native_libs
        native_libs=$(jar tf "$JAR_FILE" | grep -c "native/.*\\.so$" || echo 0)
        echo "   Native libraries found: $native_libs"
        
        # Check for main class
        if jar tf "$JAR_FILE" | grep -q "cellframe/SignTool.class"; then
            echo "   ✓ Main class found: cellframe.SignTool"
        else
            echo "   ⚠️  Warning: Main class not found"
        fi
    else
        record_test "JAR file integrity" "✗"
        echo "   Error: JAR file is corrupted or invalid"
        return 1
    fi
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