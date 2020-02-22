package ru.alexeystarchikov.moneywallet;

import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

import javax.crypto.Cipher;
import javax.crypto.CipherInputStream;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class Encryption {

    public interface Progress {
        void onProgress(float progress);
    }

    public static final String KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA1";

    private static final String CIPHER_ALGORITHM = "AES/CBC/PKCS7PADDING";

    private static final int KEY_LENGTH = 32;

    private static final int ITERATION_COUNT = 1000;

    private static final byte[] KEY = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA+VX0LwkpO9omj86HDfdX4=", Base64.DEFAULT);
    private static final byte[] SALT = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA==", Base64.DEFAULT);

    public static String encrypt(String text) {
        try {
            SecretKey key = new SecretKeySpec(KEY, "AES");
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(SALT));
            byte[] utf8EncryptedData = cipher.doFinal(text.getBytes());
            return Base64.encodeToString(utf8EncryptedData, Base64.DEFAULT);
        } catch (Exception ex) {
            ex.printStackTrace();
            return text;
        }
    }

    public static void encrypt(InputStream inputStream, OutputStream outputStream) {
        Cipher cipher;
        try {
            SecretKey key = new SecretKeySpec(KEY, "AES");
            cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(SALT));

            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                int length;
                byte[] buffer = new byte[1024];
                while ((length = inputStream.read(buffer, 0, buffer.length)) > 0) {
                    baos.write(buffer, 0, length);
                }
                byte[] b = cipher.doFinal(baos.toByteArray());
                outputStream.write(b, 0, b.length);
            }
//            byte[] fileData = new byte[inputStream.available()];
//            int read = 0;
//            while(read != fileData.length) {
//                read += inputStream.read(fileData, read, fileData.length - read);
//            }
//            byte[] b = cipher.doFinal(fileData);
//            outputStream.write(b, 0, b.length);
        } catch (Exception exception) {
            exception.printStackTrace();
        }
//        CipherOutputStream cipherOutputStream = new CipherOutputStream(outputStream, cipher);
//        int length;
//        byte[] buffer = new byte[1024];
//        try {
//            while ((length = inputStream.read(buffer)) > 0) {
//                cipherOutputStream.write(buffer, 0, length);
//            }
//        } catch (Exception exception) {
//            exception.printStackTrace();
//        }
    }

    public static String decrypt(String encryptedText) {
        try {
            SecretKey key = new SecretKeySpec(KEY, "AES");
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new IvParameterSpec(SALT));
            byte[] utf8DecryptedData = cipher.doFinal(Base64.decode(encryptedText, Base64.DEFAULT));
            return new String(utf8DecryptedData, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            ex.printStackTrace();
            return "";
        }
    }

    public static void decrypt(InputStream inputStream, OutputStream outputStream) {
        decryptStream(inputStream, outputStream, null);
    }

    public static void decrypt(InputStream inputStream, OutputStream outputStream, Progress progress) {
        decryptStream(inputStream, outputStream, progress);
    }

    private static void decryptStream(InputStream inputStream, OutputStream outputStream, Progress progress) {
        Cipher cipher = null;
        try {
            SecretKey key = new SecretKeySpec(KEY, "AES");
            cipher = Cipher.getInstance(CIPHER_ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, key, new IvParameterSpec(SALT));
        } catch (Exception exception) {
            exception.printStackTrace();
        }
        CipherInputStream cipherInputStream = new CipherInputStream(inputStream, cipher);
        int read;
        byte[] buffer = new byte[1024];
        try {
            float length = inputStream.available();
            int written = 0;
            if (progress != null) {
                progress.onProgress(0);
            }
            while ((read = cipherInputStream.read(buffer)) > 0) {
                outputStream.write(buffer, 0, read);
                written += read;
                if (progress != null) {
                    progress.onProgress(written / length);
                }
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

}
