package com.remote.server.util;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

/**
 * QR Code Generator using api.qrserver.com socket template with offline fallback.
 */
public class QRCodeGenerator {

    private static final Map<String, BufferedImage> CACHE = new ConcurrentHashMap<>();

    /**
     * Primary QR image generator.
     * Uses api.qrserver.com over HTTP socket connection as requested, with instant caching
     * and local fallback if offline.
     */
    public static BufferedImage generateQrImage(String text, int imageSize) {
        String cacheKey = text + "_" + imageSize;
        if (CACHE.containsKey(cacheKey)) {
            return CACHE.get(cacheKey);
        }

        // 1. Try fetching from api.qrserver.com using user template
        BufferedImage serverImg = fetchQrFromServer(text, imageSize);
        if (serverImg != null) {
            CACHE.put(cacheKey, serverImg);
            return serverImg;
        }

        // 2. Fallback to offline generator if network is not reachable
        BufferedImage offlineImg = generateOfflineQr(text, imageSize);
        if (offlineImg != null) {
            CACHE.put(cacheKey, offlineImg);
            return offlineImg;
        }
        return null;
    }

    /**
     * Socket-based QR fetcher from api.qrserver.com (HTTP/1.0 raw stream).
     */
    public static BufferedImage fetchQrFromServer(String data, int imageSize) {
        String host = "api.qrserver.com";
        int port = 80;

        try {
            String encodedData = URLEncoder.encode(data, StandardCharsets.UTF_8.toString());
            String path = "/v1/create-qr-code/?size=" + imageSize + "x" + imageSize + "&data=" + encodedData;

            Socket socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), 2500); // 2.5s connect timeout
            socket.setSoTimeout(3500); // 3.5s read timeout

            try (socket;
                 BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                 BufferedInputStream reader = new BufferedInputStream(socket.getInputStream())) {

                // Using HTTP/1.0 forces the server to send the raw data stream without chunking
                writer.write("GET " + path + " HTTP/1.0\r\n");
                writer.write("Host: " + host + "\r\n");
                writer.write("Connection: close\r\n\r\n");
                writer.flush();

                // 1. Skip the HTTP Headers safely
                int prev = 0, curr;
                int checkState = 0; // Tracks \r\n\r\n

                while ((curr = reader.read()) != -1) {
                    if (checkState == 0 && curr == '\r') checkState = 1;
                    else if (checkState == 1 && curr == '\n') checkState = 2;
                    else if (checkState == 2 && curr == '\r') checkState = 3;
                    else if (checkState == 3 && curr == '\n') {
                        break; // Successfully passed headers
                    } else {
                        checkState = 0; // Reset state if sequence breaks
                    }
                }

                // 2. Stream the clean raw payload directly into byte buffer
                ByteArrayOutputStream baos = new ByteArrayOutputStream();
                byte[] buffer = new byte[4096];
                int bytesRead;
                while ((bytesRead = reader.read(buffer)) != -1) {
                    baos.write(buffer, 0, bytesRead);
                }

                byte[] pngBytes = baos.toByteArray();
                if (pngBytes.length > 0) {
                    return ImageIO.read(new ByteArrayInputStream(pngBytes));
                }
            }
        } catch (Throwable e) {
            System.err.println("Notice: api.qrserver.com unreachable (" + e.getMessage() + "), using offline fallback.");
        }
        return null;
    }

    /**
     * Standalone CLI runner matching user template.
     */
    public static void main(String[] args) {
        String host = "api.qrserver.com";
        int port = 80;
        String data = args.length > 0 ? args[0] : "https://google.com";
        String outputPath = args.length > 1 ? args[1] : "qrcode.png";

        try {
            String encodedData = URLEncoder.encode(data, StandardCharsets.UTF_8.toString());
            String path = "/v1/create-qr-code/?size=150x150&data=" + encodedData;

            System.out.println("Connecting to " + host + "...");
            try (Socket socket = new Socket(host, port);
                 BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                 BufferedInputStream reader = new BufferedInputStream(socket.getInputStream())) {

                // Using HTTP/1.0 forces the server to send the raw data stream without chunking
                writer.write("GET " + path + " HTTP/1.0\r\n");
                writer.write("Host: " + host + "\r\n");
                writer.write("Connection: close\r\n\r\n");
                writer.flush();

                // 1. Skip the HTTP Headers safely
                int prev = 0, curr;
                int checkState = 0; // Tracks \r\n\r\n

                while ((curr = reader.read()) != -1) {
                    if (checkState == 0 && curr == '\r') checkState = 1;
                    else if (checkState == 1 && curr == '\n') checkState = 2;
                    else if (checkState == 2 && curr == '\r') checkState = 3;
                    else if (checkState == 3 && curr == '\n') {
                        break; // Successfully passed headers
                    } else {
                        checkState = 0; // Reset state if sequence breaks
                    }
                }

                // 2. Stream the clean raw payload directly into the PNG file
                try (FileOutputStream fos = new FileOutputStream(outputPath)) {
                    byte[] buffer = new byte[4096];
                    int bytesRead;
                    while ((bytesRead = reader.read(buffer)) != -1) {
                        fos.write(buffer, 0, bytesRead);
                    }
                }

                System.out.println("Success! Clean QR code saved to: " + outputPath);
            }
        } catch (IOException e) {
            System.err.println("Error during socket communication: " + e.getMessage());
        }
    }

    // ================= OFFLINE QR ENGINE =================

    // Galois Field GF(256) tables with primitive polynomial x^8 + x^4 + x^3 + x^2 + 1 (0x11D)
    private static final int[] EXP_TABLE = new int[512];
    private static final int[] LOG_TABLE = new int[256];

    static {
        int val = 1;
        for (int i = 0; i < 255; i++) {
            EXP_TABLE[i] = val;
            EXP_TABLE[i + 255] = val;
            LOG_TABLE[val] = i;
            val <<= 1;
            if ((val & 0x100) != 0) {
                val ^= 0x11D;
            }
        }
        LOG_TABLE[0] = 0;
    }

    private static int gfMul(int a, int b) {
        if (a == 0 || b == 0) return 0;
        return EXP_TABLE[LOG_TABLE[a] + LOG_TABLE[b]];
    }

    private static final int[][] ALIGNMENT_PATTERN_POS = {
        {}, {},
        {6, 18},
        {6, 22},
        {6, 26},
        {6, 30},
        {6, 34},
        {6, 22, 38},
        {6, 24, 42},
        {6, 26, 46},
        {6, 28, 50}
    };

    private static class VersionSpec {
        final int version;
        final int size;
        final int totalCodewords;
        final int dataCodewords;
        final int eccPerBlock;
        final int numBlocks;

        VersionSpec(int version, int totalCodewords, int dataCodewords, int eccPerBlock, int numBlocks) {
            this.version = version;
            this.size = version * 4 + 17;
            this.totalCodewords = totalCodewords;
            this.dataCodewords = dataCodewords;
            this.eccPerBlock = eccPerBlock;
            this.numBlocks = numBlocks;
        }
    }

    private static final VersionSpec[] VERSION_SPECS = {
        new VersionSpec(1, 26, 16, 10, 1),
        new VersionSpec(2, 44, 28, 16, 1),
        new VersionSpec(3, 70, 44, 26, 1),
        new VersionSpec(4, 100, 64, 18, 2),
        new VersionSpec(5, 134, 86, 24, 2),
        new VersionSpec(6, 172, 108, 16, 4)
    };

    /**
     * Offline fallback high-contrast black-on-white QR code generator.
     */
    public static BufferedImage generateOfflineQr(String text, int imageSize) {
        boolean[][] matrix = generateMatrix(text);
        int n = matrix.length;
        int quietZone = 4; // Standard 4-cell quiet zone per ISO/IEC 18004
        int totalCells = n + quietZone * 2;
        int scale = Math.max(1, imageSize / totalCells);
        int finalSize = totalCells * scale;

        BufferedImage img = new BufferedImage(finalSize, finalSize, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();

        // Standard pure white background
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, finalSize, finalSize);

        // Standard pure black modules
        g.setColor(Color.BLACK);
        for (int r = 0; r < n; r++) {
            for (int c = 0; c < n; c++) {
                if (matrix[r][c]) {
                    int x = (c + quietZone) * scale;
                    int y = (r + quietZone) * scale;
                    g.fillRect(x, y, scale, scale);
                }
            }
        }
        g.dispose();
        return img;
    }

    public static boolean[][] generateMatrix(String text) {
        byte[] textBytes = text.getBytes(StandardCharsets.UTF_8);

        // Find smallest version that fits the text in Byte Mode
        VersionSpec spec = null;
        for (VersionSpec s : VERSION_SPECS) {
            // Header overhead: 4 bits mode + 8 bits length indicator = 12 bits = 2 bytes
            if (textBytes.length + 2 <= s.dataCodewords) {
                spec = s;
                break;
            }
        }
        if (spec == null) {
            spec = VERSION_SPECS[VERSION_SPECS.length - 1];
        }

        // 1. Bitwise Data Encoding (Byte Mode: 0100)
        BitBuffer bb = new BitBuffer();
        bb.append(0b0100, 4); // Byte mode indicator
        bb.append(textBytes.length, 8); // Character count indicator (8 bits for v1-9)
        for (byte b : textBytes) {
            bb.append(b & 0xFF, 8);
        }

        // Terminator (up to 4 zeroes)
        int remBits = (spec.dataCodewords * 8) - bb.bitLength();
        bb.append(0, Math.min(4, Math.max(0, remBits)));

        // Pad to byte boundary
        while (bb.bitLength() % 8 != 0) {
            bb.append(0, 1);
        }

        // Pad with alternating 0xEC and 0x11 until full data capacity
        int[] padCodewords = {0xEC, 0x11};
        int padIdx = 0;
        while (bb.bitLength() < spec.dataCodewords * 8) {
            bb.append(padCodewords[padIdx % 2], 8);
            padIdx++;
        }

        // 2. Split data into blocks & calculate Reed-Solomon ECC for each block
        int numBlocks = spec.numBlocks;
        int dataPerBlock = spec.dataCodewords / numBlocks;
        int eccPerBlock = spec.eccPerBlock;

        byte[][] dataBlocks = new byte[numBlocks][dataPerBlock];
        byte[][] eccBlocks = new byte[numBlocks][eccPerBlock];

        int byteOffset = 0;
        for (int b = 0; b < numBlocks; b++) {
            for (int i = 0; i < dataPerBlock; i++) {
                dataBlocks[b][i] = (byte) bb.getByte(byteOffset++);
            }
            eccBlocks[b] = calculateReedSolomonEcc(dataBlocks[b], eccPerBlock);
        }

        // 3. Interleave data codewords then ECC codewords
        byte[] finalCodewords = new byte[spec.totalCodewords];
        int writeIdx = 0;
        for (int i = 0; i < dataPerBlock; i++) {
            for (int b = 0; b < numBlocks; b++) {
                finalCodewords[writeIdx++] = dataBlocks[b][i];
            }
        }
        for (int i = 0; i < eccPerBlock; i++) {
            for (int b = 0; b < numBlocks; b++) {
                finalCodewords[writeIdx++] = eccBlocks[b][i];
            }
        }

        // Convert to stream of bits (MSB first)
        BitBuffer allBits = new BitBuffer();
        for (byte cw : finalCodewords) {
            allBits.append(cw & 0xFF, 8);
        }

        // 4. Matrix Initialization (-1 = unassigned)
        int size = spec.size;
        int[][] grid = new int[size][size];
        for (int[] row : grid) Arrays.fill(row, -1);

        // Place Finder Patterns & Separators
        placeFinder(grid, 0, 0);
        placeFinder(grid, size - 7, 0);
        placeFinder(grid, 0, size - 7);

        // Place Alignment Patterns for Version 2+
        int[] alignPositions = ALIGNMENT_PATTERN_POS[spec.version];
        for (int r : alignPositions) {
            for (int c : alignPositions) {
                // Skip if overlapping with finders
                if (!((r == 6 && c == 6) ||
                      (r == 6 && c == size - 7) ||
                      (r == size - 7 && c == 6))) {
                    placeAlignment(grid, r, c);
                }
            }
        }

        // Timing Patterns at Row 6 and Column 6
        for (int i = 8; i < size - 8; i++) {
            if (grid[6][i] == -1) grid[6][i] = (i % 2 == 0) ? 1 : 0;
            if (grid[i][6] == -1) grid[i][6] = (i % 2 == 0) ? 1 : 0;
        }

        // Dark Module
        grid[size - 8][8] = 1;

        // Reserve Format Information areas
        reserveFormatInfo(grid, size);

        // 5. Data Module Placement (Zigzag starting bottom-right, going UP then DOWN)
        int bitIdx = 0;
        int totalBits = allBits.bitLength();
        int right = size - 1;

        while (right > 0) {
            if (right == 6) right--; // Skip vertical timing pattern at column 6
            int c1 = right;
            int c2 = right - 1;

            // Upward traversal when (right + 1)/2 is even; Downward when odd
            boolean goingUp = ((size - 1 - right) / 2 % 2 == 0);

            for (int step = 0; step < size; step++) {
                int r = goingUp ? (size - 1 - step) : step;
                if (grid[r][c1] == -1) {
                    grid[r][c1] = (bitIdx < totalBits) ? allBits.getBit(bitIdx++) : 0;
                }
                if (grid[r][c2] == -1) {
                    grid[r][c2] = (bitIdx < totalBits) ? allBits.getBit(bitIdx++) : 0;
                }
            }
            right -= 2;
        }

        // 6. Select Best Mask Pattern (0 through 7) based on standard ISO/IEC penalty evaluation
        int bestMask = 0;
        int minPenalty = Integer.MAX_VALUE;
        int[][] bestGrid = null;

        for (int mask = 0; mask < 8; mask++) {
            int[][] masked = copyGrid(grid);
            applyMask(masked, grid, mask, size);

            // Place format information for this mask: ECC Level M (00)
            // Format data: (ECC << 3) | mask = (0 << 3) | mask = mask
            int formatBits = calculateFormatBits(0b00, mask);
            writeFormatInfo(masked, formatBits, size);

            int penalty = evaluatePenalty(masked, size);
            if (penalty < minPenalty) {
                minPenalty = penalty;
                bestMask = mask;
                bestGrid = masked;
            }
        }

        boolean[][] result = new boolean[size][size];
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                result[r][c] = (bestGrid[r][c] == 1);
            }
        }
        return result;
    }

    // ================= HELPER FUNCTIONS =================

    private static byte[] calculateReedSolomonEcc(byte[] data, int numEcc) {
        // Generator polynomial: product of (x - 2^i) for i = 0 to numEcc-1
        int[] gen = {1};
        for (int i = 0; i < numEcc; i++) {
            int[] next = new int[gen.length + 1];
            for (int j = 0; j < gen.length; j++) {
                next[j] ^= gfMul(gen[j], EXP_TABLE[i]);
                next[j + 1] ^= gen[j];
            }
            gen = next;
        }

        int[] rem = new int[numEcc];
        for (byte b : data) {
            int factor = (b & 0xFF) ^ rem[0];
            System.arraycopy(rem, 1, rem, 0, numEcc - 1);
            rem[numEcc - 1] = 0;
            for (int j = 0; j < numEcc; j++) {
                rem[j] ^= gfMul(gen[j], factor);
            }
        }

        byte[] ecc = new byte[numEcc];
        for (int i = 0; i < numEcc; i++) {
            ecc[i] = (byte) rem[i];
        }
        return ecc;
    }

    private static void placeFinder(int[][] grid, int r0, int c0) {
        int size = grid.length;
        for (int r = -1; r <= 7; r++) {
            for (int c = -1; c <= 7; c++) {
                int gr = r0 + r;
                int gc = c0 + c;
                if (gr >= 0 && gr < size && gc >= 0 && gc < size) {
                    if (r >= 0 && r <= 6 && c >= 0 && c <= 6) {
                        boolean isBlack = (r == 0 || r == 6 || c == 0 || c == 6 || (r >= 2 && r <= 4 && c >= 2 && c <= 4));
                        grid[gr][gc] = isBlack ? 1 : 0;
                    } else {
                        // White separator boundary
                        grid[gr][gc] = 0;
                    }
                }
            }
        }
    }

    private static void placeAlignment(int[][] grid, int cr, int cc) {
        for (int r = -2; r <= 2; r++) {
            for (int c = -2; c <= 2; c++) {
                int gr = cr + r;
                int gc = cc + c;
                boolean isBlack = (Math.abs(r) == 2 || Math.abs(c) == 2 || (r == 0 && c == 0));
                grid[gr][gc] = isBlack ? 1 : 0;
            }
        }
    }

    private static void reserveFormatInfo(int[][] grid, int size) {
        for (int i = 0; i <= 8; i++) {
            if (grid[8][i] == -1) grid[8][i] = 0;
            if (grid[i][8] == -1) grid[i][8] = 0;
        }
        for (int i = 0; i < 8; i++) {
            if (grid[8][size - 1 - i] == -1) grid[8][size - 1 - i] = 0;
            if (grid[size - 1 - i][8] == -1) grid[size - 1 - i][8] = 0;
        }
    }

    private static int calculateFormatBits(int eccLevel, int maskPattern) {
        // 5 data bits: (eccLevel << 3) | maskPattern
        int data = ((eccLevel & 3) << 3) | (maskPattern & 7);
        // BCH(15, 5) code with generator polynomial 0x537 (x^10 + x^8 + x^5 + x^4 + x^2 + x + 1)
        int rem = data << 10;
        for (int i = 4; i >= 0; i--) {
            if (((rem >> (i + 10)) & 1) != 0) {
                rem ^= (0x537 << i);
            }
        }
        int bits = (data << 10) | rem;
        // Standard ISO/IEC 18004 XOR mask: 101010000010010 (0x5412)
        return bits ^ 0x5412;
    }

    private static void writeFormatInfo(int[][] grid, int bits, int size) {
        // Standard format placement (bit 14 down to bit 0):
        // Modules (8,0)..(8,5), (8,7), (8,8), (7,8), (5,8)..(0,8)
        int[] topRow = {8, 8, 8, 8, 8, 8, 8, 8, 7, 5, 4, 3, 2, 1, 0};
        int[] topCol = {0, 1, 2, 3, 4, 5, 7, 8, 8, 8, 8, 8, 8, 8, 8};

        for (int i = 0; i < 15; i++) {
            int bit = (bits >> (14 - i)) & 1; // MSB (bit 14) first
            grid[topRow[i]][topCol[i]] = bit;

            // Split pattern around bottom-left & top-right
            if (i < 7) {
                grid[size - 1 - i][8] = bit;
            } else {
                grid[8][size - 15 + i] = bit;
            }
        }
    }

    private static void applyMask(int[][] target, int[][] original, int mask, int size) {
        for (int r = 0; r < size; r++) {
            for (int c = 0; c < size; c++) {
                if (isDataModule(original, r, c, size)) {
                    boolean invert = false;
                    switch (mask) {
                        case 0: invert = (r + c) % 2 == 0; break;
                        case 1: invert = r % 2 == 0; break;
                        case 2: invert = c % 3 == 0; break;
                        case 3: invert = (r + c) % 3 == 0; break;
                        case 4: invert = ((r / 2) + (c / 3)) % 2 == 0; break;
                        case 5: invert = ((r * c) % 2) + ((r * c) % 3) == 0; break;
                        case 6: invert = (((r * c) % 2) + ((r * c) % 3)) % 2 == 0; break;
                        case 7: invert = (((r + c) % 2) + ((r * c) % 3)) % 2 == 0; break;
                    }
                    target[r][c] = invert ? (original[r][c] ^ 1) : original[r][c];
                }
            }
        }
    }

    private static boolean isDataModule(int[][] grid, int r, int c, int size) {
        // Skip Finders & Separators
        if (r <= 8 && c <= 8) return false; // Top-left
        if (r <= 8 && c >= size - 8) return false; // Top-right
        if (r >= size - 8 && c <= 8) return false; // Bottom-left
        // Skip Timing lines
        if (r == 6 || c == 6) return false;
        // Skip Dark module & Format info
        if (r == size - 8 && c == 8) return false;
        return true;
    }

    private static int evaluatePenalty(int[][] grid, int size) {
        int penalty = 0;

        // 1. Five consecutive modules of same color
        for (int r = 0; r < size; r++) {
            int count = 1;
            for (int c = 1; c < size; c++) {
                if (grid[r][c] == grid[r][c - 1]) {
                    count++;
                    if (count == 5) penalty += 3;
                    else if (count > 5) penalty += 1;
                } else {
                    count = 1;
                }
            }
        }
        for (int c = 0; c < size; c++) {
            int count = 1;
            for (int r = 1; r < size; r++) {
                if (grid[r][c] == grid[r - 1][c]) {
                    count++;
                    if (count == 5) penalty += 3;
                    else if (count > 5) penalty += 1;
                } else {
                    count = 1;
                }
            }
        }

        // 2. 2x2 blocks of same color
        for (int r = 0; r < size - 1; r++) {
            for (int c = 0; c < size - 1; c++) {
                int val = grid[r][c];
                if (val == grid[r + 1][c] && val == grid[r][c + 1] && val == grid[r + 1][c + 1]) {
                    penalty += 3;
                }
            }
        }

        return penalty;
    }

    private static int[][] copyGrid(int[][] src) {
        int[][] dst = new int[src.length][src[0].length];
        for (int i = 0; i < src.length; i++) {
            System.arraycopy(src[i], 0, dst[i], 0, src[i].length);
        }
        return dst;
    }

    private static class BitBuffer {
        private final StringBuilder sb = new StringBuilder();

        void append(int val, int numBits) {
            for (int i = numBits - 1; i >= 0; i--) {
                sb.append(((val >> i) & 1) == 1 ? '1' : '0');
            }
        }

        int bitLength() {
            return sb.length();
        }

        int getBit(int index) {
            return sb.charAt(index) == '1' ? 1 : 0;
        }

        int getByte(int byteIndex) {
            int start = byteIndex * 8;
            int val = 0;
            for (int i = 0; i < 8; i++) {
                if (start + i < sb.length() && sb.charAt(start + i) == '1') {
                    val |= (1 << (7 - i));
                }
            }
            return val;
        }
    }
}
