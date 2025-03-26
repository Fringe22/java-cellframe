/**
 *
 */
package TXSigning;

import CellframeSDK.DAPDatumTX;
import CellframeSDK.DAPWallet;
import CellframeSDK.DAPSigner;

import java.io.File;

/**
 *
 */
public class Main {
    public static void main(String[] args) {

        // Open input json file
        File input = new File("./in_test.json");
        if (!input.exists()) {
            System.out.printf("File %s is not exists.", input.getName());
            return;
        }

        DAPDatumTX tx = DAPDatumTX.fromJSON(input.toString());

        String seed = "my seed";
        String sigType = "sig_dil";
        DAPWallet wallet;
        try{
            wallet = DAPWallet.fromSeed(seed, sigType);
        } catch (Exception e) {
            System.out.printf("Exception when try to trying wallet: %s", e.getMessage());
            return;
        }

        try{
            DAPSigner.txSign(tx, wallet);
        } catch (Exception e) {
            System.out.printf("Exception when try to trying wallet: %s", e.getMessage());
            return;
        }

        System.out.println(tx.toJSON());
    }
}
