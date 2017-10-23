package ru.alexeystarchikov.moneywallet;

import android.util.Base64;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Created by alexe on 06.10.2017.
 */

public class Encryption {

    public static final String KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA1";

    private static final String CIPHER_ALGORITHM = "AES/CBC/PKCS7PADDING";

    private static final int KEY_LENGTH = 32;

    private static final int ITERATION_COUNT = 1000;

    private static final byte[] KEY = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA+VX0LwkpO9omj86HDfdX4=", Base64.DEFAULT);
    private static final byte[] SALT = Base64.decode("0l9mXwgZ8MMRPg1Cc5bFGA==", Base64.DEFAULT);

    public static String encrypt(String text) {
        try {
            SecretKey key = new SecretKeySpec(KEY, "AES");
            Cipher dcipher = Cipher.getInstance(CIPHER_ALGORITHM);
            dcipher.init(Cipher.ENCRYPT_MODE, key, new IvParameterSpec(SALT));
            byte[] utf8EncryptedData = dcipher.doFinal(text.getBytes());
            return Base64.encodeToString(utf8EncryptedData, Base64.DEFAULT);
        } catch (Exception ex) {
            ex.printStackTrace();
            return text;
        }
    }

    public static String decrypt(String encryptedText) {
        try {
            SecretKey key = new SecretKeySpec(KEY, "AES");
            Cipher dcipher = Cipher.getInstance(CIPHER_ALGORITHM);
            dcipher.init(Cipher.DECRYPT_MODE, key, new IvParameterSpec(SALT));
            byte[] utf8DecryptedData = dcipher.doFinal(Base64.decode(encryptedText, Base64.DEFAULT));
            return new String(utf8DecryptedData, "UTF-8");
        } catch (Exception ex) {
            ex.printStackTrace();
            return "";
        }
    }

}
