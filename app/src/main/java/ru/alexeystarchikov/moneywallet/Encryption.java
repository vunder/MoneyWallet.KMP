package ru.alexeystarchikov.moneywallet;

import android.content.Context;
import android.util.Base64;

import java.security.AlgorithmParameters;
import java.security.SecureRandom;
import java.security.Security;
import java.security.spec.KeySpec;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Created by alexe on 06.10.2017.
 */

public class Encryption {

    public static final String KEY_DERIVATION_ALGORITHM = "PBKDF2WithHmacSHA1";

    private static final String CIPHER_ALGORITHM = "AES/CBC/PKCS7PADDING";

    private static final int KEY_LENGTH = 128;

    private static final int ITERATION_COUNT = 1000;

    private static SecureRandom random = new SecureRandom();

//    static {
//        Security.addProvider(new org.spongycastle.jce.provider.BouncyCastleProvider());
//    }

    public static String encrypt(Context context, String plaintext)
            throws Exception {
        byte[] salt = generateSalt();
        return encrypt(plaintext, getKey(salt, "123"), salt);
    }

    private static String encrypt(String plaintext, SecretKey key, byte[] salt)
            throws Exception {
        try {
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM, "BC");

            byte[] iv = generateIv(cipher.getBlockSize());
            IvParameterSpec ivParams = new IvParameterSpec(iv);

            cipher.init(Cipher.ENCRYPT_MODE, key, ivParams);
            byte[] cipherText = cipher.doFinal(plaintext.getBytes("UTF-8"));

            String res = Base64.encodeToString(cipherText, Base64.DEFAULT);
            return res;
        } catch (Throwable e) {
            throw new Exception("Error while encryption", e);
        }
    }

    public static String foo() {
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1");
            KeySpec spec = new PBEKeySpec("123".toCharArray(), generateSalt(), ITERATION_COUNT, KEY_LENGTH);
            SecretKey tmp = factory.generateSecret(spec);
            SecretKey key = new SecretKeySpec(tmp.getEncoded(), "AES");
            Cipher dcipher = Cipher.getInstance("AES/CBC/PKCS5Padding");

            dcipher.init(Cipher.ENCRYPT_MODE, key);
            AlgorithmParameters params = dcipher.getParameters();
            byte[] iv = params.getParameterSpec(IvParameterSpec.class).getIV();
            byte[] utf8EncryptedData = dcipher.doFinal("alexey".getBytes());
            return Base64.encodeToString(utf8EncryptedData, Base64.NO_WRAP);
        } catch (Exception ex) {
            return "";
        }
    }

    public static String decrypt(Context context, String ciphertext)
            throws Exception {
        return decrypt(ciphertext, "123");
    }

    private static String decrypt(String ciphertext, String password)
            throws Exception {
        try {
            byte[] salt = generateSalt();
            SecretKey key = getKey(salt, "123");
            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM, "BC");
            byte[] iv = generateIv(cipher.getBlockSize());
//            byte[] iv = Base64.decode(fields[1]);
//            byte[] cipherBytes = Base64.decode(fields[2]);
//
//            SecretKey key = getKey(salt, password);
//            Cipher cipher = Cipher.getInstance(CIPHER_ALGORITHM, "BC");
//            IvParameterSpec ivParams = new IvParameterSpec(iv);
//            cipher.init(Cipher.DECRYPT_MODE, key, ivParams);
//            byte[] plaintext = cipher.doFinal(cipherBytes);
//            String plainrStr = new String(plaintext, "UTF-8");
//
//            return plainrStr;
            return "";
        } catch (Throwable e) {
            throw new Exception("Error while decryption", e);
        }
    }

    private static SecretKey getKey(byte[] salt, String password)
            throws Exception {
        try {
//            KeySpec keySpec = new PBEKeySpec(password.toCharArray(), salt,
//                    ITERATION_COUNT, KEY_LENGTH);
//            SecretKeyFactory keyFactory = SecretKeyFactory.getInstance(
//                    KEY_DERIVATION_ALGORITHM, "BC");
//            byte[] keyBytes = keyFactory.generateSecret(keySpec).getEncoded();
//            return new SecretKeySpec(keyBytes, "AES");

            SecretKeyFactory secretKeyFactory = SecretKeyFactory.getInstance(KEY_DERIVATION_ALGORITHM);
            char[] bText = new char[128];
            System.arraycopy(password.toCharArray(), 0, bText, 0, Math.min(128, password.toCharArray().length));
            KeySpec keySpec = new PBEKeySpec(bText, salt, ITERATION_COUNT, 128);
            SecretKey secretKey = secretKeyFactory.generateSecret(keySpec);
            return secretKey;

        } catch (Throwable e) {
            throw new Exception("Error while generating key", e);
        }
    }

    private static byte[] generateIv(int length) {
        byte[] b = new byte[length];
        random.nextBytes(b);

        return b;
    }

    private static byte[] generateSalt() {
        return "12345678".getBytes();
    }

}
