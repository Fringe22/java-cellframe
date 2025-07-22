package cellframe;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.TestInfo;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import io.qameta.allure.junit5.AllureJunit5;

import java.util.logging.Logger;

/**
 * Base test class with common setup and utilities for all tests.
 * Provides logging, mock setup, and common test infrastructure.
 */
@ExtendWith(MockitoExtension.class)
public abstract class BaseTest {
    
    protected static final Logger logger = Logger.getLogger(BaseTest.class.getName());
    
    @BeforeEach
    void setUp(TestInfo testInfo) {
        logger.info("Starting test: " + testInfo.getDisplayName());
    }
    
    @AfterEach
    void tearDown(TestInfo testInfo) {
        logger.info("Finished test: " + testInfo.getDisplayName());
    }
    
    /**
     * Helper method to create test data with consistent naming
     */
    protected String createTestIdentifier(String prefix) {
        return prefix + "_" + System.currentTimeMillis();
    }
    
    /**
     * Helper method for assertions with custom messages
     */
    protected void assertWithMessage(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
