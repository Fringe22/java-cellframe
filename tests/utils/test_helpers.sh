#!/bin/bash

# Test Helper Functions - Shared utilities for all tests
# Used by: all test scripts in tests/ directory

# Global test state variables
declare -g TEST_RESULTS=()
declare -g TEST_NAMES=()
declare -g TEST_STATUSES=()
declare -g JAR_FILE=""
declare -g TEMP_DIR="/tmp"
declare -g WALLET_PATH=""
declare -g WALLET_FILE_PATH=""

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
BLUE='\033[0;34m'
NC='\033[0m' # No Color

# Initialize test environment
init_test_environment() {
    echo "=========================================="
    echo "CELLFRAME JAVA SDK - TEST SUITE"
    echo "=========================================="
    echo "Initializing test environment..."
    echo ""

    # Find JAR file
    if [ -f build/libs/linux.jar ]; then
        JAR_FILE="build/libs/linux.jar"
    elif ls build/libs/*.jar 1> /dev/null 2>&1; then
        JAR_FILE=$(ls build/libs/*.jar | head -1)
    else
        echo "❌ ERROR: No JAR file found in build/libs/"
        exit 1
    fi

    echo "✓ Using JAR file: $JAR_FILE"
    
    # Setup test paths
    WALLET_PATH="$TEMP_DIR/test_wallet_ci"
    WALLET_FILE_PATH="${WALLET_PATH}.dwallet"
    
    echo "✓ Test environment initialized"
    echo ""
}

# Print test section header
print_section() {
    local title="$1"
    echo ""
    echo "=== $title ==="
    echo ""
}

# Print test step
print_step() {
    local step="$1"
    echo "→ $step"
}

# Print test command
print_command() {
    local cmd="$1"
    echo "   Command: $cmd"
}

# Record test result
record_test() {
    local test_name="$1"
    local status="$2"  # "✓" for pass, "✗" for fail
    
    TEST_NAMES+=("$test_name")
    TEST_STATUSES+=("$status")
    
    if [ "$status" = "✓" ]; then
        echo -e "${GREEN}✓ $test_name${NC}"
    else
        echo -e "${RED}✗ $test_name${NC}"
    fi
}

# Record test with warning
record_test_warning() {
    local test_name="$1"
    local warning_msg="$2"
    
    TEST_NAMES+=("$test_name")
    TEST_STATUSES+=("⚠️")
    
    echo -e "${YELLOW}⚠️  $test_name${NC}"
    echo "   $warning_msg"
}

# Check if test passed
test_passed() {
    local exit_code="$1"
    if [ $exit_code -eq 0 ]; then
        return 0
    else
        return 1
    fi
}

# Run command with logging
run_test_command() {
    local cmd="$1"
    local description="$2"
    
    print_step "$description"
    print_command "$cmd"
    
    # Run command and capture output
    local output
    local exit_code
    
    output=$(eval "$cmd" 2>&1)
    exit_code=$?
    
    # Print relevant output
    if [ ${#output} -gt 0 ]; then
        echo "   Output: $output"
    fi
    
    return $exit_code
}

# Extract address from wallet output
extract_address() {
    local output="$1"
    echo "$output" | grep "^Address:" | sed 's/Address: //'
}

# Validate JSON
validate_json() {
    local file="$1"
    python3 -m json.tool "$file" > /dev/null 2>&1
    return $?
}

# Get file size
get_file_size() {
    local file="$1"
    if [ -f "$file" ]; then
        stat -f%z "$file" 2>/dev/null || stat -c%s "$file" 2>/dev/null
    else
        echo "0"
    fi
}

# Create test transaction JSON
create_test_transaction() {
    local address="$1"
    local output_file="$2"
    
    # Use provided address or dummy address
    if [ -z "$address" ]; then
        address="mDummyAddressForTestingPurposesOnlyNotRealWalletAddress123456789"
    fi
    
    cat > "$output_file" << EOF
{
  "datum_type": "transaction",
  "items": [
    {
      "type": "in",
      "addr": "$address",
      "value": "1000000000"
    },
    {
      "type": "out",
      "addr": "mABCDEfghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUV",
      "value": "900000000"
    },
    {
      "type": "fee",
      "value": "100000000"
    }
  ]
}
EOF
}

# Print test summary
print_test_summary() {
    echo ""
    echo "=== TEST RESULTS SUMMARY ==="
    echo ""
    
    local total_tests=${#TEST_NAMES[@]}
    local passed_tests=0
    local failed_tests=0
    local warning_tests=0
    
    for i in "${!TEST_NAMES[@]}"; do
        local name="${TEST_NAMES[$i]}"
        local status="${TEST_STATUSES[$i]}"
        
        echo "   $status $name"
        
        if [ "$status" = "✓" ]; then
            passed_tests=$((passed_tests + 1))
        elif [ "$status" = "✗" ]; then
            failed_tests=$((failed_tests + 1))
        else
            warning_tests=$((warning_tests + 1))
        fi
    done
    
    echo ""
    echo "📊 Statistics:"
    echo "   Total tests: $total_tests"
    echo -e "   ${GREEN}Passed: $passed_tests${NC}"
    if [ $failed_tests -gt 0 ]; then
        echo -e "   ${RED}Failed: $failed_tests${NC}"
    fi
    if [ $warning_tests -gt 0 ]; then
        echo -e "   ${YELLOW}Warnings: $warning_tests${NC}"
    fi
    
    # Return overall status
    if [ $failed_tests -eq 0 ]; then
        echo ""
        echo -e "${GREEN}🎉 ALL TESTS COMPLETED SUCCESSFULLY${NC}"
        return 0
    else
        echo ""
        echo -e "${RED}❌ SOME TESTS FAILED${NC}"
        return 1
    fi
}

# Cleanup temporary test files (but keep wallet files)
cleanup_temp_files() {
    echo ""
    echo "→ Cleaning up temporary files..."
    
    # List of patterns to clean up (excluding wallet files)
    local cleanup_patterns=(
        "$TEMP_DIR/test_transaction*.json"
        "$TEMP_DIR/test_signed_transaction*.json"
        "$TEMP_DIR/max_glibc"
        "$TEMP_DIR/target_glibc"
        "$TEMP_DIR/first_version"
        "glibc-test"
    )
    
    for pattern in "${cleanup_patterns[@]}"; do
        rm -rf $pattern 2>/dev/null || true
    done
    
    echo "✓ Cleanup completed"
}

# Cleanup all test files including wallets
cleanup_test_files() {
    echo ""
    echo "→ Cleaning up test files..."
    
    # List of patterns to clean up
    local cleanup_patterns=(
        "$TEMP_DIR/test_wallet_ci*"
        "$TEMP_DIR/test_transaction*.json"
        "$TEMP_DIR/test_signed_transaction*.json"
        "$TEMP_DIR/max_glibc"
        "$TEMP_DIR/target_glibc"
        "$TEMP_DIR/first_version"
        "glibc-test"
    )
    
    for pattern in "${cleanup_patterns[@]}"; do
        rm -rf $pattern 2>/dev/null || true
    done
    
    echo "✓ Cleanup completed"
}

# Check if required tools are available
check_dependencies() {
    local missing_deps=()
    
    # Check for required commands
    if ! command -v java >/dev/null 2>&1; then
        missing_deps+=("java")
    fi
    
    if ! command -v python3 >/dev/null 2>&1; then
        missing_deps+=("python3")
    fi
    
    if ! command -v objdump >/dev/null 2>&1; then
        missing_deps+=("objdump")
    fi
    
    if ! command -v nm >/dev/null 2>&1; then
        missing_deps+=("nm")
    fi
    
    if [ ${#missing_deps[@]} -ne 0 ]; then
        echo "❌ ERROR: Missing required dependencies:"
        for dep in "${missing_deps[@]}"; do
            echo "   - $dep"
        done
        return 1
    fi
    
    return 0
}

# Export functions for use in other scripts
export -f init_test_environment
export -f print_section
export -f print_step
export -f print_command
export -f record_test
export -f record_test_warning
export -f test_passed
export -f run_test_command
export -f extract_address
export -f validate_json
export -f get_file_size
export -f create_test_transaction
export -f print_test_summary
export -f cleanup_temp_files
export -f cleanup_test_files
export -f check_dependencies 