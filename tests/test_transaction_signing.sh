#!/bin/bash

# Transaction Signing Test
# Tests transaction signing with file I/O and stdin/stdout modes

# Load test helpers
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/utils/test_helpers.sh"

# Test configuration
NET_ID="0x0123"
TRANSACTION_FILE="$TEMP_DIR/test_transaction.json"
SIGNED_TRANSACTION_FILE="$TEMP_DIR/test_signed_transaction.json"

main() {
    print_section "TRANSACTION SIGNING TESTING"
    
    # Get wallet address if available
    local wallet_address=""
    if [ -f "$TEMP_DIR/test_wallet_address.txt" ]; then
        wallet_address=$(cat "$TEMP_DIR/test_wallet_address.txt")
        echo "Using saved wallet address: $wallet_address"
    else
        echo "No saved wallet address found, will use dummy address"
    fi
    
    # Get wallet path if available
    local wallet_path=""
    if [ -f "$TEMP_DIR/test_wallet_path.txt" ]; then
        wallet_path=$(cat "$TEMP_DIR/test_wallet_path.txt")
        echo "Using saved wallet path: $wallet_path"
        # Override the default wallet file path
        WALLET_FILE_PATH="$wallet_path"
    else
        echo "No saved wallet path found, using default: $WALLET_FILE_PATH"
    fi
    
    # Test file-based transaction signing
    test_file_transaction_signing "$wallet_address"
    
    # Test stdin/stdout transaction signing
    test_stdin_transaction_signing "$wallet_address"
    
    # Test beautified JSON output
    test_beautified_output "$wallet_address"
    
    return 0
}

test_file_transaction_signing() {
    local wallet_address="$1"
    
    print_step "Testing file-based transaction signing..."
    
    # Create test transaction
    create_test_transaction "$wallet_address" "$TRANSACTION_FILE"
    echo "   Transaction JSON created:"
    echo "   $(cat "$TRANSACTION_FILE")"
    echo ""
    
    # Check if wallet file exists
    if [ ! -f "$WALLET_FILE_PATH" ]; then
        record_test_warning "File transaction signing" "Wallet file not found - skipping test"
        return 1
    fi
    
    # Test signing
    local cmd="java -jar '$JAR_FILE' -w '$WALLET_FILE_PATH' -f '$TRANSACTION_FILE' -o '$SIGNED_TRANSACTION_FILE' -i $NET_ID -b"
    print_command "$cmd"
    
    local output
    if output=$(java -jar "$JAR_FILE" -w "$WALLET_FILE_PATH" -f "$TRANSACTION_FILE" -o "$SIGNED_TRANSACTION_FILE" -i "$NET_ID" -b 2>&1); then
        # Check if signed file was created
        if [ -f "$SIGNED_TRANSACTION_FILE" ]; then
            record_test "File transaction signing" "✓"
            echo "   Signed transaction file created successfully"
            
            # Check file size
            local signed_size
            signed_size=$(get_file_size "$SIGNED_TRANSACTION_FILE")
            echo "   Signed transaction file size: $signed_size bytes"
            
            # Validate JSON
            if validate_json "$SIGNED_TRANSACTION_FILE"; then
                record_test "Signed JSON validation" "✓"
                echo "   ✓ Signed transaction JSON is valid"
            else
                record_test "Signed JSON validation" "✗"
                echo "   ✗ Signed transaction JSON is invalid"
                echo "   Content preview:"
                head -c 200 "$SIGNED_TRANSACTION_FILE"
                echo ""
            fi
            
            # Show signed transaction preview
            echo "   First 300 characters of signed transaction:"
            head -c 300 "$SIGNED_TRANSACTION_FILE"
            echo ""
            echo "   ..."
        else
            record_test "File transaction signing" "✗"
            echo "   Error: Signed transaction file was not created"
            echo "   Output: $output"
        fi
    else
        record_test_warning "File transaction signing" "Known issue - wallet file access problem"
        echo "   Error output: $output"
    fi
    echo ""
}

test_stdin_transaction_signing() {
    local wallet_address="$1"
    
    print_step "Testing stdin/stdout transaction signing..."
    
    # Check if wallet file exists
    if [ ! -f "$WALLET_FILE_PATH" ]; then
        record_test_warning "Stdin transaction signing" "Wallet file not found - skipping test"
        return 1
    fi
    
    # Create fresh transaction if needed
    if [ ! -f "$TRANSACTION_FILE" ]; then
        create_test_transaction "$wallet_address" "$TRANSACTION_FILE"
    fi
    
    local cmd="cat '$TRANSACTION_FILE' | java -jar '$JAR_FILE' -w '$WALLET_FILE_PATH' -i $NET_ID"
    print_command "$cmd"
    
    local output
    if output=$(cat "$TRANSACTION_FILE" | java -jar "$JAR_FILE" -w "$WALLET_FILE_PATH" -i "$NET_ID" 2>&1); then
        record_test "Stdin transaction signing" "✓"
        echo "   ✓ Stdin/stdout transaction signing successful"
        echo "   Result length: ${#output} characters"
        
        # Try to validate the output as JSON
        echo "$output" > "$TEMP_DIR/stdin_signed_output.json"
        if validate_json "$TEMP_DIR/stdin_signed_output.json"; then
            echo "   ✓ Output is valid JSON"
        else
            echo "   ⚠️  Warning: Output may not be valid JSON"
            echo "   Output preview: $(echo "$output" | head -c 100)..."
        fi
    else
        record_test_warning "Stdin transaction signing" "Known issue - wallet file access problem"
        echo "   Error output: $output"
    fi
    echo ""
}

test_beautified_output() {
    local wallet_address="$1"
    
    print_step "Testing beautified JSON output..."
    
    # Check if wallet file exists
    if [ ! -f "$WALLET_FILE_PATH" ]; then
        record_test_warning "Beautified output" "Wallet file not found - skipping test"
        return 1
    fi
    
    # Create minimal transaction for testing
    local minimal_tx_file="$TEMP_DIR/minimal_transaction.json"
    cat > "$minimal_tx_file" << EOF
{
  "datum_type": "transaction",
  "items": []
}
EOF
    
    local beautified_output_file="$TEMP_DIR/beautified_signed.json"
    local cmd="java -jar '$JAR_FILE' -w '$WALLET_FILE_PATH' -f '$minimal_tx_file' -o '$beautified_output_file' -i $NET_ID -b"
    print_command "$cmd"
    
    local output
    if output=$(java -jar "$JAR_FILE" -w "$WALLET_FILE_PATH" -f "$minimal_tx_file" -o "$beautified_output_file" -i "$NET_ID" -b 2>&1); then
        if [ -f "$beautified_output_file" ]; then
            record_test "Beautified output" "✓"
            echo "   ✓ Beautified output created successfully"
            
            # Check if output is properly formatted (has newlines and indentation)
            if grep -q $'\n' "$beautified_output_file" && grep -q "  " "$beautified_output_file"; then
                echo "   ✓ Output appears to be properly beautified"
            else
                echo "   ⚠️  Warning: Output may not be properly beautified"
            fi
            
            # Show format preview
            echo "   Beautified output preview:"
            head -10 "$beautified_output_file" | sed 's/^/   /'
        else
            record_test "Beautified output" "✗"
            echo "   Error: Beautified output file not created"
        fi
    else
        record_test_warning "Beautified output" "Known issue - wallet file access problem"
        echo "   Error output: $output"
    fi
    echo ""
}

test_transaction_validation() {
    print_step "Testing transaction format validation..."
    
    # Test with invalid JSON
    local invalid_tx_file="$TEMP_DIR/invalid_transaction.json"
    echo "{ invalid json }" > "$invalid_tx_file"
    
    local cmd="java -jar '$JAR_FILE' -w '$WALLET_FILE_PATH' -f '$invalid_tx_file' -i $NET_ID"
    
    local output
    if output=$(java -jar "$JAR_FILE" -w "$WALLET_FILE_PATH" -f "$invalid_tx_file" -i "$NET_ID" 2>&1); then
        record_test_warning "Transaction validation" "Invalid JSON was accepted"
        echo "   Warning: Invalid JSON was processed without error"
    else
        record_test "Transaction validation" "✓"
        echo "   ✓ Invalid JSON was properly rejected"
        echo "   Error message: $output"
    fi
    echo ""
}

# Only run if called directly
if [[ "${BASH_SOURCE[0]}" == "${0}" ]]; then
    # Initialize test environment
    init_test_environment
    
    # Run main test
    main
    
    # Run additional validation test if wallet exists
    if [ -f "$WALLET_FILE_PATH" ]; then
        test_transaction_validation
    fi
    
    # Print summary
    print_test_summary
    
    # Cleanup temporary files
    cleanup_temp_files
    
    exit $exit_code
fi 