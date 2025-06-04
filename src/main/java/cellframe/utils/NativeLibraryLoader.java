package cellframe.utils;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class NativeLibraryLoader {
    private static final String NATIVE_FOLDER = "/native/";
    private static boolean loaded = false;
    private static final List<File> tempFiles = new ArrayList<>();

    // New method to determine if the runtime environment is Android
    private static boolean isAndroidEnvironment() {
        try {
            // Check for the presence of an Android-specific class
            Class.forName("android.os.Build");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    private static String getPlatform() {
        String os = System.getProperty("os.name").toLowerCase();
        if (os.contains("mac")) {
            return "darwin";
        } else if (os.contains("linux")) {
            return "linux";
        } else if (os.contains("windows")) {
            return "windows";
        }
        throw new RuntimeException("Unsupported operating system: " + os);
    }

    public static void loadNativeLibraries() {
        if (loaded) {
            return;
        }

        if (isAndroidEnvironment()) {
            System.out.println("Detected Android environment. Using System.loadLibrary.");
            try {
                // Use the standard Android way of loading the library
                // The library name must be the same as the .so file name without the prefix 'lib' and suffix '.so'.
                System.loadLibrary("dap_wallet");
                loaded = true; // Mark as loaded
                System.out.println("Native library dap_wallet loaded successfully via System.loadLibrary.");
                return; // Interrupt the rest of the loading logic
            } catch (UnsatisfiedLinkError e) {
                System.err.println("Failed to load native library dap_wallet via System.loadLibrary: " + e.getMessage());
                // Can generate an exception if it is critical
                throw new RuntimeException("Failed to load native library on Android", e);
            }
        }


        try {
            String platform = getPlatform();
            String arch = System.getProperty("os.arch").toLowerCase();
            System.out.println("Loading native libraries for platform: " + platform + ", arch: " + arch);

            Path tempDir = Files.createTempDirectory("native-libs");
            tempDir.toFile().deleteOnExit();
            System.out.println("Created temporary directory: " + tempDir);

            String nativePath = NATIVE_FOLDER + platform + "/" + arch;
            System.out.println("Looking for libraries in: " + nativePath);

            String extension = "";
            if (platform.equals("darwin")) {
                extension = "dylib";
            } else if (platform.equals("linux")) {
                extension = "so";
            } else if (platform.equals("windows")) {
                extension = "dll";
            }

            String jniLibrary = "libdap_wallet." + platform + "." + arch + "." + extension;
            System.out.println("Attempting to load JNI library: " + jniLibrary + " from path: " + nativePath);

            // List all resources on classpath for debugging
            try {
                ClassLoader classLoader = NativeLibraryLoader.class.getClassLoader();
                InputStream resourceStream = classLoader.getResourceAsStream(nativePath.substring(1));
                System.out.println("Resource stream for directory: " + (resourceStream != null ? "found" : "not found"));

                // Try to list resources in the jar
                InputStream rootStream = classLoader.getResourceAsStream("/");
                System.out.println("Root resource stream: " + (rootStream != null ? "found" : "not found"));

                // Try direct path
                InputStream directStream = classLoader.getResourceAsStream(nativePath + "/" + jniLibrary);
                System.out.println("Direct resource stream for library: " + (directStream != null ? "found" : "not found"));
            } catch (Exception e) {
                System.out.println("Error listing resources: " + e.getMessage());
                e.printStackTrace();
            }

            loadLibrary(nativePath + "/" + jniLibrary, tempDir);

            List<String> libraries = getResourceFiles(nativePath);
            System.out.println("Found additional libraries: " + libraries);

            for (String library : libraries) {
                if (library.endsWith(".so") || library.endsWith(".dylib") || library.endsWith(".dll")) {
                    System.out.println("Loading library: " + library);
                    loadLibrary(nativePath + "/" + library, tempDir);
                }
            }

            loaded = true; // Mark as loaded
            System.out.println("All native libraries loaded successfully");
        } catch (IOException e) {
            e.printStackTrace();
            throw new RuntimeException("Failed to load native libraries: " + e.getMessage(), e);
        }
    }

    private static void loadLibrary(String resourcePath, Path tempDir) throws IOException {
        System.out.println("Attempting to load library from: " + resourcePath);
        try (InputStream in = NativeLibraryLoader.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                // Try alternate path format
                String alternatePath = resourcePath;
                if (resourcePath.startsWith("/")) {
                    alternatePath = resourcePath.substring(1);
                } else {
                    alternatePath = "/" + resourcePath;
                }

                System.out.println("Library not found, trying alternate path: " + alternatePath);
                InputStream altIn = NativeLibraryLoader.class.getResourceAsStream(alternatePath);

                if (altIn == null) {
                    throw new RuntimeException("Cannot find native library: " + resourcePath +
                            "\nAlso tried: " + alternatePath +
                            "\nPlease ensure the library is properly packaged in the jar under the native directory.");
                }

                System.out.println("Found library using alternate path");
                try (InputStream altStream = altIn) {
                    extractAndLoadLibrary(alternatePath, altStream, tempDir);
                }
                return;
            }

            extractAndLoadLibrary(resourcePath, in, tempDir);
        }
    }

    private static void extractAndLoadLibrary(String resourcePath, InputStream in, Path tempDir) throws IOException {
        String fileName = resourcePath.substring(resourcePath.lastIndexOf('/') + 1);
        File tempFile = new File(tempDir.toFile(), fileName);
        tempFiles.add(tempFile);
        tempFile.deleteOnExit();

        System.out.println("Extracting library to: " + tempFile.getAbsolutePath());
        try (FileOutputStream out = new FileOutputStream(tempFile)) {
            byte[] buffer = new byte[1024];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
        }

        // Make the file executable
        tempFile.setExecutable(true);

        // Load the library
        System.out.println("Loading extracted library: " + tempFile.getAbsolutePath());
        try {
            System.load(tempFile.getAbsolutePath());
            System.out.println("Successfully loaded library: " + fileName);
        } catch (UnsatisfiedLinkError e) {
            System.err.println("Failed to load native library: " + fileName);
            System.err.println("Error: " + e.getMessage());
            System.err.println("Library path: " + tempFile.getAbsolutePath());
            e.printStackTrace();
            throw new RuntimeException("Failed to load native library: " + fileName, e);
        }
    }

    private static List<String> getResourceFiles(String path) throws IOException {
        List<String> filenames = new ArrayList<>();

        // Try with starting slash
        try (InputStream in = NativeLibraryLoader.class.getResourceAsStream(path)) {
            if (in != null) {
                String[] files = new String(in.readAllBytes()).split("\\n");
                for (String file : files) {
                    if (file.trim().length() > 0) {
                        filenames.add(file.trim());
                    }
                }
                return filenames;
            }
        } catch (Exception e) {
            System.out.println("Error listing resources with starting slash: " + e.getMessage());
        }

        // Try without starting slash
        if (path.startsWith("/")) {
            try (InputStream in = NativeLibraryLoader.class.getResourceAsStream(path.substring(1))) {
                if (in != null) {
                    String[] files = new String(in.readAllBytes()).split("\\n");
                    for (String file : files) {
                        if (file.trim().length() > 0) {
                            filenames.add(file.trim());
                        }
                    }
                }
            } catch (Exception e) {
                System.out.println("Error listing resources without starting slash: " + e.getMessage());
            }
        }

        return filenames;
    }

    public static void cleanup() {
        System.out.println("Cleaning up temporary files...");
        for (File file : tempFiles) {
            if (file.exists()) {
                System.out.println("Deleting: " + file.getAbsolutePath());
                file.delete();
            }
        }
        tempFiles.clear();
        System.out.println("Cleanup complete");
    }
}