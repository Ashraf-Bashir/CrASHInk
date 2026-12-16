package com.crashink.updater;

import android.content.Context;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.AtomicFile;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

final class SigningKeyVault {
    private static final String ALIAS = "crashink-device-local-firmware-signing-v1";
    private final AtomicFile protectedKey;

    SigningKeyVault(Context context) {
        protectedKey = new AtomicFile(new File(context.getNoBackupFilesDir(), "wifi-signer-v1"));
    }

    boolean configured() { return protectedKey.getBaseFile().isFile(); }

    private KeyStore keyStore() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        return store;
    }

    private SecretKey wrappingKey(boolean create) throws Exception {
        SecretKey key = (SecretKey) keyStore().getKey(ALIAS, null);
        if (key != null) return key;
        if (!create) throw new IOException("Signing key unavailable. Import the original key again.");
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256).build());
        return generator.generateKey();
    }

    void importFrom(InputStream source) throws Exception {
        byte[] pem = LocalFirmwareSigner.readBounded(source, 16384);
        byte[] der = null;
        try {
            PrivateKey key = LocalFirmwareSigner.parsePem(pem);
            LocalFirmwareSigner.requireMatchingKey(key, LocalFirmwareSigner.trustedReceiver());
            der = key.getEncoded();
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, wrappingKey(true));
            byte[] nonce = cipher.getIV();
            if (nonce.length != 12) throw new IOException("Unexpected Android key store nonce.");
            byte[] encrypted = cipher.doFinal(der);
            FileOutputStream stream = protectedKey.startWrite();
            try {
                stream.write(nonce);
                stream.write(encrypted);
                protectedKey.finishWrite(stream);
            } catch (IOException failure) {
                protectedKey.failWrite(stream);
                throw failure;
            }
        } finally {
            Arrays.fill(pem, (byte) 0);
            if (der != null) Arrays.fill(der, (byte) 0);
        }
    }

    PrivateKey load() throws Exception {
        byte[] record;
        try (InputStream input = protectedKey.openRead()) {
            record = LocalFirmwareSigner.readBounded(input, 16384);
        }
        if (record.length <= 28) throw new IOException("Import the original signing key again.");
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, wrappingKey(false), new GCMParameterSpec(128, record, 0, 12));
        byte[] der = cipher.doFinal(record, 12, record.length - 12);
        try {
            PrivateKey key = LocalFirmwareSigner.decodeKey(der);
            LocalFirmwareSigner.requireMatchingKey(key, LocalFirmwareSigner.trustedReceiver());
            return key;
        } finally {
            Arrays.fill(der, (byte) 0);
        }
    }

    void remove() throws Exception {
        keyStore().deleteEntry(ALIAS);
        protectedKey.delete();
        if (configured()) throw new IOException("Cannot remove the encrypted key file.");
    }
}
