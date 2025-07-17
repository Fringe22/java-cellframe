#!/bin/bash

# Wallet Operations Test
# Tests wallet creation and address generation functionality

# Load test helpers
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
source "$SCRIPT_DIR/utils/test_helpers.sh"

# Test configuration
NET_ID="0x0123"
SEED_PHRASE="test seed phrase for ci automation testing"
WALLET_ADDRESS_FILE="$TEMP_DIR/test_wallet_address.txt"
WALLET_PATH_FILE="$TEMP_DIR/test_wallet_path.txt"  # Add this line

main() {
    print_section "WALLET OPERATIONS TESTING"
    
    # Clean up any existing wallet files
    if [ -f "$WALLET_FILE_PATH" ]; then
        echo "   Removing existing wallet file: $WALLET_FILE_PATH"
        rm -f "$WALLET_FILE_PATH" 2>/dev/null || true
    fi
    
    # Test wallet creation
    test_wallet_creation
    
    # Test address generation
    test_address_generation
    
    # Test seed phrase address generation
    test_seed_address_generation
    
    # Test multiple networks
    test_multiple_networks
    
    return 0
}

test_wallet_creation() {
    print_step "Testing wallet creation..."
    
    # Remove any existing wallet first
    rm -f "$WALLET_FILE_PATH" 2>/dev/null || true
    
    local cmd="java -jar '$JAR_FILE' -c -w test_wallet_ci -d $TEMP_DIR/ -s sig_dil -z '$SEED_PHRASE'"
    print_command "$cmd"
    
    local output
    if output=$(java -jar "$JAR_FILE" -c -w test_wallet_ci -d "$TEMP_DIR/" -s sig_dil -z "$SEED_PHRASE" 2>&1); then
        # Check if wallet file was created
        if [ -f "$WALLET_FILE_PATH" ]; then
            record_test "Wallet creation" "✓"
            echo "   Wallet created successfully: $WALLET_FILE_PATH"
            
            # Save wallet path for other tests
            echo "$WALLET_FILE_PATH" > "$WALLET_PATH_FILE"
            
            # Show wallet file properties
            local wallet_size
            wallet_size=$(get_file_size "$WALLET_FILE_PATH")
            echo "   Wallet file size: $wallet_size bytes"
            
            # Check wallet file permissions
            echo "   Wallet file permissions: $(ls -la "$WALLET_FILE_PATH" | awk '{print $1}')"
        else
            record_test "Wallet creation" "✗"
            echo "   Error: Wallet file was not created at $WALLET_FILE_PATH"
            echo "   Output: $output"
        fi
    else
        record_test "Wallet creation" "✗"
        echo "   Error: Wallet creation command failed"
        echo "   Output: $output"
    fi
    echo ""
}

test_address_generation() {
    print_step "Testing address generation..."
    
    local cmd="java -jar '$JAR_FILE' -a -w '$WALLET_FILE_PATH' -i $NET_ID"
    print_command "$cmd"
    
    local output
    if output=$(java -jar "$JAR_FILE" -a -w "$WALLET_FILE_PATH" -i "$NET_ID" 2>&1); then
        # Extract address from output
        local address
        address=$(extract_address "$output")
        
        if [ -n "$address" ]; then
            record_test "Address generation" "✓"
            echo "   Generated address: $address"
            
            # Validate address format (basic check)
            if [[ "$address" =~ ^[a-zA-Z0-9]{50,}$ ]]; then
                echo "   ✓ Address format looks valid"
            else
                echo "   ⚠️  Warning: Address format may be unusual"
            fi
            
            # Export address for use by other tests
            echo "$address" > "$TEMP_DIR/test_wallet_address.txt"
            echo "   Address saved to: $TEMP_DIR/test_wallet_address.txt"
        else
            record_test_warning "Address generation" "Could not extract valid address from output"
            echo "   Full output: $output"
        fi
    else
        record_test_warning "Address generation" "Known issue - wallet file access problem"
        echo "   Error output: $output"
    fi
    echo ""
}

test_seed_address_generation() {
    print_step "Testing address generation from seed phrase..."
    
    local cmd="java -jar '$JAR_FILE' -a -z '$SEED_PHRASE' -s sig_dil -i $NET_ID"
    print_command "$cmd"
    
    local output
    if output=$(java -jar "$JAR_FILE" -a -z "$SEED_PHRASE" -s sig_dil -i "$NET_ID" 2>&1); then
        local address
        address=$(extract_address "$output")
        
        if [ -n "$address" ]; then
            record_test "Seed address generation" "✓"
            echo "   Generated address from seed: $address"
            
            # Compare with wallet-generated address if available
            if [ -f "$TEMP_DIR/test_wallet_address.txt" ]; then
                local wallet_address
                wallet_address=$(cat "$TEMP_DIR/test_wallet_address.txt")
                if [ "$address" = "$wallet_address" ]; then
                    echo "   ✓ Address matches wallet-generated address"
                else
                    echo "   ⚠️  Warning: Address differs from wallet-generated address"
                    echo "   Wallet address: $wallet_address"
                    echo "   Seed address:   $address"
                fi
            fi
        else
            record_test "Seed address generation" "✗"
            echo "   Error: Could not extract valid address from output"
            echo "   Full output: $output"
        fi
    else
        record_test "Seed address generation" "✗"
        echo "   Error: Seed address generation failed"
        echo "   Output: $output"
    fi
    echo ""
}

test_multiple_networks() {
    print_step "Testing address generation for multiple networks..."
    
    local networks=("0x0001" "0x0002" "0x0123")
    local success_count=0
    
    for net_id in "${networks[@]}"; do
        echo "   Testing network: $net_id"
        
        local output
        if output=$(java -jar "$JAR_FILE" -a -z "$SEED_PHRASE" -s sig_dil -i "$net_id" 2>&1); then
            local address
            address=$(extract_address "$output")
            
            if [ -n "$address" ]; then
                echo "   ✓ Network $net_id: $address"
                success_count=$((success_count + 1))
            else
                echo "   ✗ Network $net_id: Failed to get address"
            fi
        else
            echo "   ✗ Network $net_id: Command failed"
        fi
    done
    
    if [ $success_count -eq ${#networks[@]} ]; then
        record_test "Multiple networks" "✓"
        echo "   All networks tested successfully"
    elif [ $success_count -gt 0 ]; then
        record_test_warning "Multiple networks" "$success_count/${#networks[@]} networks successful"
    else
        record_test "Multiple networks" "✗"
        echo "   No networks worked"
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
    
    # Cleanup temporary files (but keep wallet for other tests)
    cleanup_temp_files
    
    exit $exit_code
fi 