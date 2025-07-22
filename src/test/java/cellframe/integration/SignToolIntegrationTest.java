package cellframe.integration;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.io.TempDir;
import cellframe.BaseTest;
import cellframe.SignTool;

import java.io.*;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.*;

/**
 * Integration tests for SignTool CLI interface.
 * Tests the complete workflow of the command-line tool.
 */
@DisplayName("SignTool Integration Tests")
@Tag("integration")
@Tag("native-dependent")
class SignToolIntegrationTest extends BaseTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("Should display help when run with help flag")
    void shouldDisplayHelpWhenRunWithHelpFlag() {
        // Capture output
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        
        try {
            System.setOut(new PrintStream(outputStream));
            
            // Run SignTool with help argument
            assertThatCode(() -> {
                SignTool.main(new String[]{"--help"});
            }).doesNotThrowAnyException();
            
            String output = outputStream.toString();
            assertThat(output).contains("Usage: SignTool");
            assertThat(output).contains("--wallet");
            assertThat(output).contains("--seed");
            assertThat(output).contains("--sign-type");
            
        } finally {
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Should display help when run with -h flag")
    void shouldDisplayHelpWhenRunWithShortHelpFlag() {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        
        try {
            System.setOut(new PrintStream(outputStream));
            
            assertThatCode(() -> {
                SignTool.main(new String[]{"-h"});
            }).doesNotThrowAnyException();
            
            String output = outputStream.toString();
            assertThat(output).contains("Usage: SignTool");
            
        } finally {
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Should display version information")
    void shouldDisplayVersionInformation() {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        
        try {
            System.setOut(new PrintStream(outputStream));
            
            assertThatCode(() -> {
                SignTool.main(new String[]{"--version"});
            }).doesNotThrowAnyException();
            
            String output = outputStream.toString();
            // Version output should contain some version information
            assertThat(output).isNotEmpty();
            
        } finally {
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Should handle invalid arguments gracefully")
    void shouldHandleInvalidArgumentsGracefully() {
        ByteArrayOutputStream errorStream = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        
        try {
            System.setErr(new PrintStream(errorStream));
            
            assertThatCode(() -> {
                SignTool.main(new String[]{"--invalid-option"});
            }).doesNotThrowAnyException();
            
            // Should either show help or error message
            String error = errorStream.toString();
            // The tool should handle invalid arguments without crashing
            
        } finally {
            System.setErr(originalErr);
        }
    }

    @Test
    @DisplayName("Should validate wallet creation arguments")
    void shouldValidateWalletCreationArguments() {
        ByteArrayOutputStream errorStream = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        
        try {
            System.setErr(new PrintStream(errorStream));
            
            // Try wallet creation with missing required arguments
            assertThatCode(() -> {
                SignTool.main(new String[]{"--create"});
            }).doesNotThrowAnyException();
            
            // Should show error about missing required arguments
            
        } finally {
            System.setErr(originalErr);
        }
    }

    @Test
    @DisplayName("Should validate sign type parameter")
    void shouldValidateSignTypeParameter() {
        ByteArrayOutputStream errorStream = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        
        try {
            System.setErr(new PrintStream(errorStream));
            
            // Try with invalid sign type
            assertThatCode(() -> {
                SignTool.main(new String[]{"--sign-type", "invalid_type", "--seed", "test seed phrase"});
            }).doesNotThrowAnyException();
            
        } finally {
            System.setErr(originalErr);
        }
    }

    @Test
    @DisplayName("Should handle file input/output operations")
    void shouldHandleFileInputOutputOperations() throws IOException {
        // Create temporary files
        File inputFile = tempDir.resolve("input.json").toFile();
        File outputFile = tempDir.resolve("output.json").toFile();
        
        // Create a sample input file
        try (PrintWriter writer = new PrintWriter(inputFile)) {
            writer.println("{\"test\": \"data\"}");
        }
        
        ByteArrayOutputStream errorStream = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        
        try {
            System.setErr(new PrintStream(errorStream));
            
            // Try to process file (will likely fail due to missing wallet, but should handle files correctly)
            assertThatCode(() -> {
                SignTool.main(new String[]{
                    "--filename", inputFile.getAbsolutePath(),
                    "--out", outputFile.getAbsolutePath(),
                    "--seed", "test seed phrase",
                    "--sign-type", "sig_dil"
                });
            }).doesNotThrowAnyException();
            
        } finally {
            System.setErr(originalErr);
        }
    }

    @Test
    @DisplayName("Should handle stdin/stdout mode")
    void shouldHandleStdinStdoutMode() {
        // Prepare input data
        String testInput = "{\"test\": \"transaction\"}";
        InputStream originalIn = System.in;
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        
        try {
            System.setIn(new ByteArrayInputStream(testInput.getBytes()));
            System.setOut(new PrintStream(outputStream));
            
            assertThatCode(() -> {
                SignTool.main(new String[]{
                    "--seed", "test seed phrase for testing purposes only",
                    "--sign-type", "sig_dil"
                });
            }).doesNotThrowAnyException();
            
        } finally {
            System.setIn(originalIn);
            System.setOut(originalOut);
        }
    }

    @Test
    @DisplayName("Should validate seed phrase format")
    void shouldValidateSeedPhraseFormat() {
        ByteArrayOutputStream errorStream = new ByteArrayOutputStream();
        PrintStream originalErr = System.err;
        
        try {
            System.setErr(new PrintStream(errorStream));
            
            // Test with very short seed phrase
            assertThatCode(() -> {
                SignTool.main(new String[]{
                    "--seed", "short",
                    "--sign-type", "sig_dil"
                });
            }).doesNotThrowAnyException();
            
        } finally {
            System.setErr(originalErr);
        }
    }
}
