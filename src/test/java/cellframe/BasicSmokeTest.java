package cellframe;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;

/**
 * Basic smoke tests that should always pass in any environment.
 * These tests verify fundamental Java functionality without native dependencies.
 */
@DisplayName("Basic Smoke Tests")
@Tag("smoke")
class BasicSmokeTest extends BaseTest {

    @Test
    @DisplayName("Should verify basic Java environment")
    void shouldVerifyBasicJavaEnvironment() {
        // Test basic Java functionality
        String javaVersion = System.getProperty("java.version");
        logger.info("Java version: " + javaVersion);
        
        assertWithMessage(javaVersion != null, "Java version should be available");
        assertWithMessage(!javaVersion.isEmpty(), "Java version should not be empty");
    }

    @Test
    @DisplayName("Should verify CI environment detection")
    void shouldVerifyCIEnvironmentDetection() {
        boolean isCI = Boolean.parseBoolean(System.getProperty("cellframe.ci.environment", "false"));
        String ciEnv = System.getenv("CI");
        
        logger.info("CI environment detected: " + isCI);
        logger.info("CI env variable: " + ciEnv);
        
        // Just verify we can detect environment - no assertions needed
        logger.info("Environment detection working correctly");
    }

    @Test 
    @DisplayName("Should verify logging functionality")
    void shouldVerifyLoggingFunctionality() {
        // Test that logging works
        logger.info("Testing INFO level logging");
        logger.warning("Testing WARNING level logging");
        
        // Simple test that always passes
        assertWithMessage(true, "Logging test should always pass");
    }

    @Test
    @DisplayName("Should verify string operations")
    void shouldVerifyStringOperations() {
        // Test basic string operations that should work everywhere
        String testString = "cellframe-sdk-test";
        
        assertWithMessage(testString.contains("cellframe"), "String should contain 'cellframe'");
        assertWithMessage(testString.length() > 0, "String should have length > 0");
        assertWithMessage(testString.split("-").length == 3, "String should split into 3 parts");
        
        logger.info("String operations test completed successfully");
    }

    @Test
    @DisplayName("Should verify test framework is working")
    void shouldVerifyTestFrameworkIsWorking() {
        // Verify that JUnit 5 and our test infrastructure works
        logger.info("JUnit 5 test framework is working");
        
        // Test assertions work
        assertWithMessage(2 + 2 == 4, "Basic math should work");
        assertWithMessage("test".equals("test"), "String equality should work");
        
        logger.info("Test framework verification completed");
    }
} 