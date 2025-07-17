#!/bin/bash

# Main Test Runner
# Executes all Cellframe Java SDK tests in a logical order

# Script directory and navigation
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR/.."  # Go to project root

# Load test helpers
source "$SCRIPT_DIR/utils/test_helpers.sh"

# Test configuration
PARALLEL_MODE=false
FAIL_FAST=false
SELECTED_TESTS=()

# Available tests in execution order
declare -a AVAILABLE_TESTS=(
    "test_basic_functionality.sh"
    "test_glibc_compatibility.sh" 
    "test_wallet_operations.sh"
    "test_transaction_signing.sh"
)

# Test results tracking
declare -a TEST_FILES=()
declare -a TEST_RESULTS=()

print_usage() {
    echo "Usage: $0 [OPTIONS] [TESTS...]"
    echo ""
    echo "Options:"
    echo "  -h, --help          Show this help message"
    echo "  -f, --fail-fast     Stop on first test failure"
    echo "  -p, --parallel      Run tests in parallel (experimental)"
    echo "  -l, --list          List available tests"
    echo "  -v, --verbose       Enable verbose output"
    echo ""
    echo "Available tests:"
    for test in "${AVAILABLE_TESTS[@]}"; do
        echo "  ${test%.sh}"
    done
    echo ""
    echo "Examples:"
    echo "  $0                                    # Run all tests"
    echo "  $0 test_basic_functionality           # Run specific test"
    echo "  $0 -f test_wallet_operations          # Run with fail-fast"
    echo "  $0 test_basic test_wallet             # Run multiple tests"
}

parse_arguments() {
    while [[ $# -gt 0 ]]; do
        case $1 in
            -h|--help)
                print_usage
                exit 0
                ;;
            -f|--fail-fast)
                FAIL_FAST=true
                shift
                ;;
            -p|--parallel)
                PARALLEL_MODE=true
                shift
                ;;
            -l|--list)
                echo "Available tests:"
                for test in "${AVAILABLE_TESTS[@]}"; do
                    echo "  ${test%.sh}"
                done
                exit 0
                ;;
            -v|--verbose)
                set -x
                shift
                ;;
            -*)
                echo "Unknown option: $1"
                print_usage
                exit 1
                ;;
            *)
                # Add .sh extension if not present
                if [[ "$1" == *.sh ]]; then
                    SELECTED_TESTS+=("$1")
                else
                    SELECTED_TESTS+=("$1.sh")
                fi
                shift
                ;;
        esac
    done
}

validate_test_selection() {
    if [ ${#SELECTED_TESTS[@]} -eq 0 ]; then
        # No tests specified, run all
        SELECTED_TESTS=("${AVAILABLE_TESTS[@]}")
        return 0
    fi
    
    # Validate selected tests exist
    for selected in "${SELECTED_TESTS[@]}"; do
        local found=false
        for available in "${AVAILABLE_TESTS[@]}"; do
            if [ "$selected" = "$available" ]; then
                found=true
                break
            fi
        done
        
        if [ "$found" = false ]; then
            echo "❌ ERROR: Test not found: $selected"
            echo "Available tests:"
            for test in "${AVAILABLE_TESTS[@]}"; do
                echo "  ${test%.sh}"
            done
            exit 1
        fi
    done
}

run_single_test() {
    local test_file="$1"
    local test_path="$SCRIPT_DIR/$test_file"
    
    if [ ! -f "$test_path" ]; then
        echo "❌ ERROR: Test file not found: $test_path"
        return 1
    fi
    
    if [ ! -x "$test_path" ]; then
        chmod +x "$test_path"
    fi
    
    echo ""
    echo "🧪 Running test: ${test_file%.sh}"
    echo "========================================"
    
    local start_time=$(date +%s)
    
    # Run the test
    if "$test_path"; then
        local end_time=$(date +%s)
        local duration=$((end_time - start_time))
        echo ""
        echo "✅ Test ${test_file%.sh} completed successfully in ${duration}s"
        TEST_RESULTS+=("PASS")
        return 0
    else
        local end_time=$(date +%s)
        local duration=$((end_time - start_time))
        echo ""
        echo "❌ Test ${test_file%.sh} failed after ${duration}s"
        TEST_RESULTS+=("FAIL")
        return 1
    fi
}

run_tests_sequential() {
    local total_tests=${#SELECTED_TESTS[@]}
    local passed_tests=0
    local failed_tests=0
    
    echo "🚀 Starting test execution (sequential mode)"
    echo "Tests to run: $total_tests"
    echo ""
    
    for test_file in "${SELECTED_TESTS[@]}"; do
        TEST_FILES+=("$test_file")
        
        if run_single_test "$test_file"; then
            passed_tests=$((passed_tests + 1))
        else
            failed_tests=$((failed_tests + 1))
            
            if [ "$FAIL_FAST" = true ]; then
                echo ""
                echo "❌ FAIL-FAST MODE: Stopping due to test failure"
                break
            fi
        fi
    done
    
    return $failed_tests
}

run_tests_parallel() {
    echo "🚀 Starting test execution (parallel mode)"
    echo "Tests to run: ${#SELECTED_TESTS[@]}"
    echo ""
    
    local pids=()
    local temp_dir="/tmp/cellframe_test_results_$$"
    mkdir -p "$temp_dir"
    
    # Start all tests in background
    for i in "${!SELECTED_TESTS[@]}"; do
        local test_file="${SELECTED_TESTS[$i]}"
        local result_file="$temp_dir/result_$i"
        
        TEST_FILES+=("$test_file")
        
        (
            if run_single_test "$test_file" > "$result_file.log" 2>&1; then
                echo "PASS" > "$result_file"
            else
                echo "FAIL" > "$result_file"
            fi
        ) &
        
        pids+=($!)
    done
    
    # Wait for all tests to complete
    echo "Waiting for parallel tests to complete..."
    for pid in "${pids[@]}"; do
        wait $pid
    done
    
    # Collect results
    local failed_tests=0
    for i in "${!TEST_FILES[@]}"; do
        local result_file="$temp_dir/result_$i"
        if [ -f "$result_file" ]; then
            local result=$(cat "$result_file")
            TEST_RESULTS+=("$result")
            if [ "$result" = "FAIL" ]; then
                failed_tests=$((failed_tests + 1))
            fi
        else
            TEST_RESULTS+=("ERROR")
            failed_tests=$((failed_tests + 1))
        fi
    done
    
    # Show results
    echo ""
    echo "📊 Parallel test results:"
    for i in "${!TEST_FILES[@]}"; do
        local test_name="${TEST_FILES[$i]%.sh}"
        local result="${TEST_RESULTS[$i]}"
        echo "  $result: $test_name"
    done
    
    # Cleanup
    rm -rf "$temp_dir"
    
    return $failed_tests
}

print_final_summary() {
    local failed_tests=$1
    local total_tests=${#TEST_FILES[@]}
    local passed_tests=$((total_tests - failed_tests))
    
    echo ""
    echo "========================================"
    echo "🏁 FINAL TEST SUMMARY"
    echo "========================================"
    echo ""
    
    for i in "${!TEST_FILES[@]}"; do
        local test_name="${TEST_FILES[$i]%.sh}"
        local result="${TEST_RESULTS[$i]}"
        
        case "$result" in
            "PASS")
                echo -e "   ${GREEN}✓ $test_name${NC}"
                ;;
            "FAIL")
                echo -e "   ${RED}✗ $test_name${NC}"
                ;;
            *)
                echo -e "   ${YELLOW}? $test_name (error)${NC}"
                ;;
        esac
    done
    
    echo ""
    echo "📊 Results:"
    echo "   Total tests: $total_tests"
    echo -e "   ${GREEN}Passed: $passed_tests${NC}"
    if [ $failed_tests -gt 0 ]; then
        echo -e "   ${RED}Failed: $failed_tests${NC}"
    fi
    
    echo ""
    if [ $failed_tests -eq 0 ]; then
        echo -e "${GREEN}🎉 ALL TESTS PASSED!${NC}"
        echo "The Cellframe Java SDK is working correctly."
    else
        echo -e "${RED}❌ $failed_tests TEST(S) FAILED${NC}"
        echo "Please check the test output above for details."
    fi
    
    echo "========================================"
}

main() {
    # Parse command line arguments
    parse_arguments "$@"
    
    # Validate test selection
    validate_test_selection
    
    # Check if we're in the right directory
    if [ ! -f "build.gradle.kts" ]; then
        echo "❌ ERROR: Not in project root directory"
        echo "Please run this script from the java-cellframe project root"
        exit 1
    fi
    
    # Check dependencies
    if ! check_dependencies; then
        echo "❌ ERROR: Missing required dependencies"
        exit 1
    fi
    
    # Initialize test environment
    echo "=========================================="
    echo "CELLFRAME JAVA SDK - COMPREHENSIVE TEST SUITE"
    echo "=========================================="
    echo ""
    
    # Check for JAR file
    if [ -f build/libs/linux.jar ]; then
        echo "✓ Found JAR file: build/libs/linux.jar"
    elif ls build/libs/*.jar 1> /dev/null 2>&1; then
        echo "✓ Found JAR file: $(ls build/libs/*.jar | head -1)"
    else
        echo "❌ ERROR: No JAR file found in build/libs/"
        echo "Please build the project first: ./gradlew build"
        exit 1
    fi
    
    echo "✓ Test environment ready"
    echo ""
    
    # Run tests
    local failed_tests
    if [ "$PARALLEL_MODE" = true ]; then
        run_tests_parallel
        failed_tests=$?
    else
        run_tests_sequential
        failed_tests=$?
    fi
    
    # Print final summary
    print_final_summary $failed_tests
    
    # Exit with appropriate code
    exit $failed_tests
}

# Set up signal handling
trap 'echo ""; echo "🛑 Tests interrupted by user"; exit 130' INT TERM

# Make sure we're executable
chmod +x "$SCRIPT_DIR"/*.sh 2>/dev/null || true

# Run main function
main "$@" 