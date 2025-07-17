package cellframe;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import cellframe.crypto.EncKey;
import cellframe.datum.Tx;
import cellframe.crypto.Signer;
import cellframe.utils.Helpers;
import cellframe.wallet.NetID;
import cellframe.wallet.Wallet;
import cellframe.wallet.WalletAddress;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;
import java.io.InputStreamReader;
import java.io.BufferedWriter;
import java.io.FileWriter;  


public class SignTool {
    private static final String HELP_TEXT = 
        "Usage: SignTool {-w, --wallet <path_to_wallet_file> | -z, --seed <seed_phrase> -s <sign_type>} [OPTIONS] | " +
        "{-c -w <wallet_name> -d <path_to_save_wallet_file> -s <sign_type> -z <seed_phrase>} | " +
        "{-a {-w <path_to_wallet_file> | -z, --seed <seed_phrase> -s <sign_type>} -i 0x<net_id>}\n\r" +
        "Signs the datum passed to the input using specified wallet and sends its items in the json-format.\n\r" +
        "Datum sign options:\n\r" +
        "\t-w, --wallet     specifies path to the wallet for datum sign or wallet name\n\r" +
        "\t-p, --password   specifies walled password if needed\n\r" +
        "\t-f, --filename   specifies input json-file with datum items. If not specified, it will be received from stdin\n\r" +
        "\t-o, --out        specifies output json-file. If not specified, it will be sent into stdout\n\r" +
        "\t-b, --beauty     enables output JSON beautification\n\r" +
        "\t-z, --seed       specifies the seed phrase\n\r" +
        "\t-s, --sign-type  specifies wallet sign type. Available options: sig_dil, sig_falcon\n\r" +
        "\t-x, --sha2       use sha256 hash function for seed hashing\n\r" +
        "\n\r" +
        "\t-c, --create     creates the wallet -w with password -p\n\r" +
        "Wallet creation options:\n\r" +
        "\t-w, --wallet     specifies wallet name\n\r" +
        "\t-d, --path       specifies path to save wallet file\n\r" +
        "\t-s, --sign-type  specifies wallet sign type. Available options: sig_dil, sig_falcon\n\r" +
        "\t-z, --seed       specifies the seed phrase\n\r" +
        "\t-x, --sha2       use sha256 hash function for seed hashing\n\r" +
        "\t-0, --version0   use legacy Dashboard-compatible hashing. Implies sha256 automatically\n\r" +
        "Wallet get address:\n\r" +
        "\t-a, --get-addr   prints wallet address in the specified net\n\r" +
        "\t-w, --wallet     specifies path to the wallet file\n\r" +
        "\t-z, --seed       specifies the seed phrase\n\r" +
        "\t-s, --sign-type  specifies wallet sign type. Available options: sig_dil, sig_falcon\n\r" +
        "\t-x, --sha2       use sha256 hash function for seed hashing\n\r" +
        "\t-0, --version0   use legacy Dashboard-compatible hashing. Implies sha256 automatically\n\r" +
        "\t-i, --net-id     hex id of the net\n\r";

    private static Map<String, String> parseArgs(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--version":
                    options.put("version", "true");
                    break;
                case "-w":
                case "--wallet":
                    if (i + 1 < args.length) options.put("wallet", args[++i]);
                    break;
                case "-p":
                case "--password":
                    if (i + 1 < args.length) options.put("password", args[++i]);
                    break;
                case "-f":
                case "--filename":
                    if (i + 1 < args.length) options.put("filename", args[++i]);
                    break;
                case "-o":
                case "--out":
                    if (i + 1 < args.length) options.put("out", args[++i]);
                    break;
                case "-b":
                case "--beauty":
                    options.put("beauty", "true");
                    break;
                case "-z":
                case "--seed":
                    if (i + 1 < args.length) options.put("seed", args[++i]);
                    break;
                case "-s":
                case "--sign-type":
                    if (i + 1 < args.length) options.put("sign-type", args[++i]);
                    break;
                case "-x":
                case "--sha2":
                    options.put("sha2", "true");
                    break;
                case "-c":
                case "--create":
                    options.put("create", "true");
                    break;
                case "-d":
                case "--path":
                    if (i + 1 < args.length) options.put("path", args[++i]);
                    break;
                case "-0":
                case "--version0":
                    options.put("version0", "true");
                    break;
                case "-a":
                case "--get-addr":
                    options.put("get-addr", "true");
                    break;
                case "-i":
                case "--net-id":
                    if (i + 1 < args.length) options.put("net-id", args[++i]);
                    break;
                case "-h":
                case "--help":
                    options.put("help", "true");
                    break;
                default:
                    System.err.println("Unknown option: " + arg);
                    break;
            }
        }
        return options;
    }

    private static void handleGetAddress(Map<String, String> options) {
        try {
            String walletPath = options.get("wallet");
            String netIdHex = options.get("net-id");
            String seed = options.get("seed");
            
            if ((walletPath == null && seed == null) || netIdHex == null) {
                System.err.println("Error: Wallet path or seed and network ID are required for get-addr command");
                return;
            }
  
            WalletAddress address = null;
            if (walletPath != null) {
                Wallet wallet = Wallet.fromFile(new File(walletPath), options.get("password"));
                address = wallet.getAddress(NetID.fromHex(netIdHex));
            } else {
                EncKey encKey = EncKey.fromSeed(EncKey.EncKeyType.SIG_DILITHIUM, seed);
                address = WalletAddress.fromEncKey(encKey, NetID.fromHex(netIdHex));
            }
        
            System.out.println("Address: " + address.toString());
           
        } catch (Exception e) {
            System.err.println("Error getting address: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void handleCreateWallet(Map<String, String> options) {
        try {
            String walletName = options.get("wallet");
            String walletPath = options.get("path");
            String seed = options.get("seed");
            String signTypeStr = options.get("sign-type") != null ? options.get("sign-type") : "sig_dil";
            String password = options.get("password");

            if (walletName == null || walletPath == null) {
                System.err.println("Error: Wallet name, path, and sign-type are required for wallet creation");
                return;
            }

            Wallet.WalletType signType = Wallet.WalletType.fromString(signTypeStr);
            Wallet wallet = Wallet.create(Paths.get(walletPath), walletName, signType, password, seed);

            System.out.println("Wallet created successfully: " + walletPath + walletName);
        } catch (Exception e) {
            System.err.println("Error creating wallet: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String readInput(String filename) throws IOException {
        StringBuilder input = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(filename))) {
            String line;
            while ((line = reader.readLine()) != null) {
                    input.append(line);
            }
        }
        return input.toString();
    }
    
    private static String readInput(InputStream inputStream) throws IOException {
        StringBuilder input = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            String line;
            while ((line = reader.readLine()) != null) {
                input.append(line); 
            }
        }
        return input.toString();
    }
    
    private static void writeOutput(String output, String filename) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filename))) {
            writer.write(output);
        }
    }   
    
    private static void handleSignData(Map<String, String> options) {
        try {
            String walletPath = options.get("wallet");
            String filename = options.get("filename") != null ? options.get("filename") : null;
            String out = options.get("out") != null ? options.get("out") : null;
            String password = options.get("password") != null ? options.get("password") : null;
            String signTypeStr = options.get("sign-type") != null ? options.get("sign-type") : "sig_dil";
            String seed = options.get("seed") != null ? options.get("seed") : null;
            String netIdHex = options.get("net-id") != null ? options.get("net-id") : null;

            if (walletPath == null && seed == null)
            {
                System.err.println("Error: wallet path or seed are required");
                return;
            }

            if (netIdHex == null) {
                System.err.println("Error: net id is required");
                return;
            }

            String input = filename != null ? readInput(filename) : readInput(System.in);
            if (input == null) {
                System.err.println("Error: input is required");
                return;
            }

            EncKey encKey = walletPath != null ? 
                            Wallet.fromFile(new File(walletPath), password).getEncKey() :
                            EncKey.fromSeed(EncKey.EncKeyType.SIG_DILITHIUM, seed);

            Tx datumTx = Tx.fromJson(input);
            Signer signer = new Signer(encKey);
            Tx signedDatumTx = signer.signDatumTx(datumTx);

            if (out != null) {
                writeOutput(signedDatumTx.toJson(), out);
            } else {
                System.out.println(signedDatumTx.toJson());
            }
        }
        catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        if (args.length == 0) {
            System.out.println(HELP_TEXT);
            System.exit(1);
        }

        Map<String, String> options = parseArgs(args);

        if (options.containsKey("version")) {
            System.out.println(loadVersion());
            System.exit(0);
        }

        if (options.containsKey("help")) {
            System.out.println(HELP_TEXT);
            System.exit(0);
        }

        if (options.containsKey("get-addr")) {
            handleGetAddress(options);
        } else if (options.containsKey("create")) {
            handleCreateWallet(options);
        } else if (options.containsKey("wallet") || options.containsKey("seed")) {
            handleSignData(options);
        } else {
            System.out.println(HELP_TEXT);
            System.exit(1);
        }
    }

    /**
     * Loads version from version.properties resource file
     * @return version string or "unknown" if not found
     */
    private static String loadVersion() {
        try (InputStream input = SignTool.class.getClassLoader().getResourceAsStream("version.properties")) {
            if (input != null) {
                Properties props = new Properties();
                props.load(input);
                return props.getProperty("version", "unknown");
            }
        } catch (IOException e) {
            // Log error but don't crash the application
            System.err.println("Warning: Could not load version.properties: " + e.getMessage());
        }
        return "unknown";
    }
} 