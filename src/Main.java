/**
 * Author: Jonathan Vu, Harman Sandhu, MINGCHUN KAO
 */
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

public class Main {

    public static void main(String[] args) {
        if (args == null || args.length < 2) {
            System.out.println("Usage: java Main <c|d|t> <inputFile> [outputFile]");
            System.out.println("\nRunning required tests instead...\n");
            testMyCuckooTable();
            testLZW();
            return;
        }

        String mode = args[0];
        String inputFile = args[1];

        if ("c".equals(mode) && args.length == 3) {
            runCompress(inputFile, args[2]);
        } else if ("d".equals(mode) && args.length == 3) {
            runDecompress(inputFile, args[2]);
        } else if ("t".equals(mode)) {
            // use t to run full trace
            runFullTrace(inputFile);
        } else {
            System.out.println("Invalid command. Use 'c' for compress, 'd' for decompress, or 't' for full trace.");
        }
    }

    private static void runCompress(String inputFile, String outputFile) {
        try {
            System.out.println("Input file: " + inputFile);
            long t1 = System.nanoTime();
            byte[] originalBytes = Files.readAllBytes(Paths.get(inputFile));
            String originalText = new String(originalBytes, "ISO-8859-1");
            long t2 = System.nanoTime();
            double readMs = (t2 - t1) / 1_000_000.0;

            int origBytes = originalBytes.length;
            int origKib = (int) Math.round(origBytes / 1024.0);

            System.out.printf("original length: %d bytes = %d kibibytes.\n", origBytes, origKib);
            System.out.printf("Reading time: %.1f milliseconds\n\n", readMs);

            System.out.println("**** ENCODING ****");
            LZW lzw = new LZW();

            long encStart = System.currentTimeMillis();
            byte[] compressed = lzw.compress(originalText);
            long encEnd = System.currentTimeMillis();
            double encTimeMs = (encEnd - encStart);

            Files.write(Paths.get(outputFile), compressed);

            int compBytes = compressed.length;
            int compKib = (int) Math.round(compBytes / 1024.0);
            int compRatio = (int) Math.round((compBytes * 100.0) / origBytes);

            System.out.println("total number of LZW codes: " + lzw.getTotalCodes());
            System.out.printf("compressed size: %d bits = %d bytes = %d kibibytes.\n", lzw.getTotalBits(), compBytes, compKib);
            System.out.printf("compression ratio: %d%%\n", compRatio);
            System.out.println("maximum number of evictions: " + lzw.getMaxEvictions());
            System.out.printf("average number of evictions: %.7f\n", lzw.getAverageEvictions());
            System.out.printf("Table occupancy at reset: %.2f%%\n", lzw.getOccupancyAtReset());
            System.out.printf("encoding time: %.1f milliseconds\n\n", encTimeMs);

        } catch (IOException e) {
            System.out.println("Error reading/writing files: " + e.getMessage());
        }
    }

    private static void runDecompress(String inputFile, String outputFile) {
        try {
            System.out.println("Input file: " + inputFile);
            System.out.println("**** DECODING ****");

            byte[] compressedBytes = Files.readAllBytes(Paths.get(inputFile));
            LZW lzw = new LZW();

            long decStart = System.currentTimeMillis();
            String restoredText = lzw.decompress(compressedBytes);
            byte[] restoredBytes = restoredText.getBytes("ISO-8859-1");
            long decEnd = System.currentTimeMillis();
            double decTimeMs = (decEnd - decStart);

            Files.write(Paths.get(outputFile), restoredBytes);

            int decBytes = restoredBytes.length;
            int decKib = (int) Math.round(decBytes / 1024.0);

            System.out.printf("decoded length: %d bytes = %d kibiytes.\n", decBytes, decKib);
            System.out.printf("decoding time: %.1f milliseconds\n\n", decTimeMs);

        } catch (IOException e) {
            System.out.println("Error reading/writing files: " + e.getMessage());
        }
    }

    // use "t file.txt" to run full trace
    private static void runFullTrace(String inputFile) {
        try {
            // read original file
            System.out.println("Input file: " + inputFile);
            long t1 = System.nanoTime();
            byte[] originalBytes = Files.readAllBytes(Paths.get(inputFile));
            String originalText = new String(originalBytes, "ISO-8859-1");
            long t2 = System.nanoTime();
            System.out.printf("original length: %d bytes = %d kibibytes.\n", originalBytes.length, Math.round(originalBytes.length / 1024.0));
            System.out.printf("Reading time: %.1f milliseconds\n\n", (t2 - t1) / 1_000_000.0);

            // 2. compressed
            System.out.println("**** ENCODING ****");
            LZW lzw = new LZW();
            long encStart = System.currentTimeMillis();
            byte[] compressed = lzw.compress(originalText);
            long encEnd = System.currentTimeMillis();

            int compBytes = compressed.length;
            System.out.println("total number of LZW codes: " + lzw.getTotalCodes());
            System.out.printf("compressed size: %d bits = %d bytes = %d kibibytes.\n", lzw.getTotalBits(), compBytes, Math.round(compBytes / 1024.0));
            System.out.printf("compression ratio: %d%%\n", Math.round((compBytes * 100.0) / originalBytes.length));
            System.out.println("maximum number of evictions: " + lzw.getMaxEvictions());
            System.out.printf("average number of evictions: %.7f\n", lzw.getAverageEvictions());
            System.out.printf("encoding time: %.1f milliseconds\n\n", (double)(encEnd - encStart));

            // 3. decompressed
            System.out.println("**** DECODING ****");
            long decStart = System.currentTimeMillis();
            String restoredText = lzw.decompress(compressed);
            byte[] restoredBytes = restoredText.getBytes("ISO-8859-1");
            long decEnd = System.currentTimeMillis();

            System.out.printf("decoded length: %d bytes = %d kibiytes.\n", restoredBytes.length, Math.round(restoredBytes.length / 1024.0));
            System.out.printf("decoding time: %.1f milliseconds\n\n", (double)(decEnd - decStart));

            // 4. compare
            System.out.println("**** COMPARING ****");
            if (Arrays.equals(originalBytes, restoredBytes)) {
                System.out.println("Decompressed file MATCHES the original!");
            } else {
                System.out.println("Decompressed file DOES NOT MATCH the original!");
            }

        } catch (IOException e) {
            System.out.println("Error during full trace: " + e.getMessage());
        }
    }

    public static void testMyCuckooTable() {
        System.out.println("=== testMyCuckooTable ===");
        MyCuckooTable<String, Integer> table = new MyCuckooTable<>();
        int targetKeys = 2 * MyCuckooTable.TABSIZE;
        int added = 0;
        for (int i = 0; i < targetKeys; i++) {
            String key = "RandomKey_" + Math.random();
            if (table.put(key, i)) added++;
            else break;
        }
        System.out.printf("Attempted %d keys, Successfully added: %d keys\n", targetKeys, added);
        System.out.printf("Final Occupancy: %.2f%%\n", table.getOccupancyPercent());
    }

    public static void testLZW() {
        System.out.println("\n=== testLZW ===");
        String testString = "ABABABAB_testing_compression_and_decompression_ABABABAB";
        LZW lzw = new LZW();
        byte[] compressed = lzw.compress(testString);
        String decompressed = lzw.decompress(compressed);

        System.out.println("Original: " + testString);
        System.out.println("Match?  : " + testString.equals(decompressed));
    }
}