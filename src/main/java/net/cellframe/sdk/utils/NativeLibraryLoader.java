package net.cellframe.sdk.utils;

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

        try {
            String platform = getPlatform();
            String arch = System.getProperty("os.arch").toLowerCase();
            System.out.println("Loading native libraries for platform: " + platform + ", arch: " + arch);

            Path tempDir = Files.createTempDirectory("native-libs");
            tempDir.toFile().deleteOnExit();
            System.out.println("Created temporary directory: " + tempDir);

            String nativePath = NATIVE_FOLDER + platform + "/" + arch;
            System.out.println("Looking for libraries in: " + nativePath);
            
            String jniLibrary = "libdap_wallet." + platform + "." + arch + "." + (platform.equals("darwin") ? "dylib" : "so");
            System.out.println("Attempting to load JNI library: " + jniLibrary);
            loadLibrary(nativePath + "/" + jniLibrary, tempDir);
            
            List<String> libraries = getResourceFiles(nativePath);
            System.out.println("Found additional libraries: " + libraries);
            
            for (String library : libraries) {
                if (library.endsWith(".so") || library.endsWith(".dylib") || library.endsWith(".dll")) {
                    System.out.println("Loading library: " + library);
                    loadLibrary(nativePath + "/" + library, tempDir);
                }
            }

            loaded = true;
            System.out.println("All native libraries loaded successfully");
        } catch (IOException e) {
            throw new RuntimeException("Failed to load native libraries", e);
        }
    }

    private static void loadLibrary(String resourcePath, Path tempDir) throws IOException {
        System.out.println("Attempting to load library from: " + resourcePath);
        try (InputStream in = NativeLibraryLoader.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new RuntimeException("Cannot find native library: " + resourcePath + 
                    "\nPlease ensure the library is properly packaged in the jar under the native directory.");
            }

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
                throw new RuntimeException("Failed to load native library: " + fileName + 
                    "\nError: " + e.getMessage() + 
                    "\nLibrary path: " + tempFile.getAbsolutePath(), e);
            }
        }
    }

    private static List<String> getResourceFiles(String path) throws IOException {
        List<String> filenames = new ArrayList<>();
        try (InputStream in = NativeLibraryLoader.class.getResourceAsStream(path)) {
            if (in != null) {
                String[] files = new String(in.readAllBytes()).split("\n");
                for (String file : files) {
                    if (file.trim().length() > 0) {
                        filenames.add(file.trim());
                    }
                }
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