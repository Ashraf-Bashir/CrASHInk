package com.crashink.updater;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.MessageDigest;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;

final class LocalFirmwareSigner {
    static final int MAX_IMAGE = 6553600;
    private static final byte[] SUFFIX = "CRASHOTA1".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] BOARD_PREFIX = "CROSSPOINT-BOARD-V1:".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] BOARD = "x4pro;".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] PROOF = "CrASHInk Android signer key check v1".getBytes(StandardCharsets.US_ASCII);
    // Matches the X4 Pro Wi-Fi receiver's pinned public key. Never a private key.
    private static final String RECEIVER_PUBLIC = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEAvkvq+2wEci6kZ5V418RRs68kaEGwVVKcXKAT8fH8nioBruh+YuvL3c7y8shz2547JLuVCXBPfyGk0ec639oaF8cBTg4av8b8V2uoeWc3ELkZlEUSaogEeJZFXhsN3jYWctrCtL+dbea1lxFAAbXZr56EKCaojlEN9SV8T8k6XDIbRKv56FM8UrIFQY4PUAHxCIB7W3jnviAtz5CDCNUnzQNWLqmapMdYtZPp85wSMLX6taBqv8aBBceIZGqG16QDpRme+3MO+2rNU3EpPSCu+bV0rIPjzxsV4khvyfa+vQufcjRBq4GX/qx0c/Hv9qxsYdsB9egnyhwcz7oweMr/swIDAQAB";

    static byte[] readBounded(InputStream input, int limit) throws IOException {
        if (input == null) throw new IOException("Unable to open the selected file.");
        byte[] buffer = new byte[limit + 1];
        try {
            int length = 0;
            while (length < buffer.length) {
                int n = input.read(buffer, length, buffer.length - length);
                if (n < 0) break;
                if (n == 0) {
                    int one = input.read();
                    if (one < 0) break;
                    buffer[length++] = (byte) one;
                } else length += n;
            }
            if (length > limit) throw new IOException("Selected file is too large.");
            return Arrays.copyOf(buffer, length);
        } finally {
            Arrays.fill(buffer, (byte) 0);
        }
    }

    static PrivateKey parsePem(byte[] pem) throws Exception {
        byte[] prefix = "-----BEGIN PRIVATE KEY-----".getBytes(StandardCharsets.US_ASCII);
        byte[] end = "-----END PRIVATE KEY-----".getBytes(StandardCharsets.US_ASCII);
        byte[] rsaPrefix = "-----BEGIN RSA PRIVATE KEY-----".getBytes(StandardCharsets.US_ASCII);
        byte[] rsaEnd = "-----END RSA PRIVATE KEY-----".getBytes(StandardCharsets.US_ASCII);
        int start = 0, n = pem.length;
        while (start < n && whitespace(pem[start])) ++start;
        while (n > start && whitespace(pem[n - 1])) --n;
        boolean rsa = matches(pem, start, rsaPrefix);
        if (rsa) { prefix = rsaPrefix; end = rsaEnd; }
        if (!matches(pem, start, prefix) || n - end.length < start + prefix.length
                || !matches(pem, n - end.length, end))
            throw new IOException("Choose an unencrypted RSA private key in PEM format.");
        byte[] base64 = new byte[n - end.length - start - prefix.length];
        int len = 0;
        byte[] der = null, wrapped = null;
        try {
            for (int i = start + prefix.length; i < n - end.length; ++i)
                if (!whitespace(pem[i])) base64[len++] = pem[i];
            java.nio.ByteBuffer decoded = Base64.getDecoder().decode(java.nio.ByteBuffer.wrap(base64, 0, len));
            der = decoded.array();
            wrapped = rsa ? wrapRsa(der) : der;
            return decodeKey(wrapped);
        } finally {
            Arrays.fill(base64, (byte) 0);
            if (wrapped != null) Arrays.fill(wrapped, (byte) 0);
            if (der != null) Arrays.fill(der, (byte) 0);
        }
    }

    static PrivateKey decodeKey(byte[] der) throws Exception {
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(der));
    }

    // Wrap an OpenSSL legacy PKCS#1 RSA private key in a PKCS#8 envelope.
    private static byte[] wrapRsa(byte[] der) {
        byte[] header = {2, 1, 0, 48, 13, 6, 9, 42, (byte) 134, 72,
                (byte) 134, (byte) 247, 13, 1, 1, 1, 5, 0};
        int size = header.length + 4 + der.length;
        byte[] result = new byte[4 + size];
        result[0] = 48; result[1] = (byte) 130;
        result[2] = (byte) (size >>> 8); result[3] = (byte) size;
        System.arraycopy(header, 0, result, 4, header.length);
        int at = 4 + header.length;
        result[at] = 4; result[at + 1] = (byte) 130;
        result[at + 2] = (byte) (der.length >>> 8); result[at + 3] = (byte) der.length;
        System.arraycopy(der, 0, result, at + 4, der.length);
        return result;
    }

    static PublicKey trustedReceiver() throws Exception {
        return KeyFactory.getInstance("RSA").generatePublic(
                new X509EncodedKeySpec(Base64.getDecoder().decode(RECEIVER_PUBLIC)));
    }

    static void requireMatchingKey(PrivateKey key, PublicKey receiver) throws Exception {
        Signature proof = Signature.getInstance("SHA256withRSA");
        proof.initSign(key);
        proof.update(PROOF);
        byte[] signature = proof.sign();
        proof.initVerify(receiver);
        proof.update(PROOF);
        if (signature.length != 256 || !proof.verify(signature))
            throw new IOException("This key does not match the X4 Pro receiver.");
    }

    static boolean hasSignature(byte[] image) {
        return image.length >= 24 + 256 + SUFFIX.length && matches(image, image.length - SUFFIX.length, SUFFIX);
    }

    private static boolean whitespace(byte b) { return b == ' ' || b == '\n' || b == '\r' || b == '\t'; }
    private static boolean matches(byte[] bytes, int at, byte[] pattern) {
        if (at < 0 || at > bytes.length - pattern.length) return false;
        for (int i = 0; i < pattern.length; ++i) if (bytes[at + i] != pattern[i]) return false;
        return true;
    }
    private static long little32(byte[] bytes, int at) {
        return (bytes[at] & 255L) | (bytes[at + 1] & 255L) << 8
                | (bytes[at + 2] & 255L) << 16 | (bytes[at + 3] & 255L) << 24;
    }

    static void validateRaw(byte[] image) throws Exception {
        if (image.length < 24 + 16 + 32 || image.length > MAX_IMAGE
                || (image[0] & 255) != 0xe9 || image[12] != 9 || image[13] != 0 || image[23] != 1)
            throw new IOException("Select a raw CrASHInk X4 Pro image with a SHA-256 footer.");
        int count = image[1] & 255, at = 24, checksum = 0xef;
        boolean tagged = false;
        if (count < 1 || count > 16) throw new IOException("Firmware segment count is invalid.");
        for (int seg = 0; seg < count; ++seg) {
            if (at > image.length - 8) throw new IOException("Firmware segment is truncated.");
            long size = little32(image, at + 4);
            at += 8;
            if (size > image.length - at) throw new IOException("Firmware segment is truncated.");
            int end = at + (int) size;
            for (; at < end; ++at) {
                checksum ^= image[at] & 255;
                if (at <= end - BOARD_PREFIX.length && matches(image, at, BOARD_PREFIX)) {
                    int modelAt = at + BOARD_PREFIX.length;
                    if (modelAt > end - BOARD.length || !matches(image, modelAt, BOARD))
                        throw new IOException("Firmware is tagged for a different reader.");
                    tagged = true;
                }
            }
        }
        int end = (at + 16) & ~15;
        if (!tagged || end + 32 != image.length || (image[end - 1] & 255) != checksum)
            throw new IOException("Missing X4 Pro tag or invalid firmware checksum/size.");
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        sha.update(image, 0, end);
        if (!MessageDigest.isEqual(sha.digest(), Arrays.copyOfRange(image, end, image.length)))
            throw new IOException("Firmware SHA-256 footer does not match.");
    }

    static void sign(byte[] image, OutputStream output, PrivateKey key) throws Exception {
        validateRaw(image);
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(key);
        signature.update(image);
        byte[] signed = signature.sign();
        if (signed.length != 256) throw new IOException("Expected a 2048-bit RSA key.");
        output.write(image);
        output.write(signed);
        output.write(SUFFIX);
    }
}
