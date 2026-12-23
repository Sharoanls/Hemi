package com.himalayan450.garage;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * The lock on a group ride. The code the riders share gives the key and the name of the channel; the relay in between sees neither the code nor where anyone is.
 */
public final class GroupCrypt {
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    static final int CODE = 12;
    private static final int ROUNDS = 60000, IV = 12, TAG_BITS = 128;

    public final String topic;
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public GroupCrypt(String code) throws GeneralSecurityException {
        byte[] b = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(new PBEKeySpec(clean(code).toCharArray(), "hemi-group-1".getBytes(StandardCharsets.UTF_8), ROUNDS, 384)).getEncoded();
        key = new SecretKeySpec(b, 0, 32, "AES");
        StringBuilder t = new StringBuilder("hemi/g1/");
        for (int i = 32; i < 48; i++) t.append(String.format(java.util.Locale.ROOT, "%02x", b[i]));
        topic = t.toString();
    }

    /** A new code: twelve letters and digits that cannot be mistaken for each other. */
    public static String newCode() {
        SecureRandom r = new SecureRandom();
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < CODE; i++) s.append(LETTERS.charAt(r.nextInt(LETTERS.length())));
        return s.toString();
    }

    public static String clean(String code) {
        return code == null ? "" : code.toUpperCase(java.util.Locale.ROOT).replace('0', 'O').replace('1', 'I').replaceAll("[^A-Z2-9]", "").replace("O", "").replace("I", "");
    }

    public static boolean valid(String code) { return clean(code).length() == CODE; }

    public byte[] seal(String text) throws GeneralSecurityException {
        byte[] iv = new byte[IV];
        random.nextBytes(iv);
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, iv));
        byte[] body = c.doFinal(text.getBytes(StandardCharsets.UTF_8));
        byte[] out = Arrays.copyOf(iv, IV + body.length);
        System.arraycopy(body, 0, out, IV, body.length);
        return out;
    }

    /** The text, or null for anything that was not sealed with this code. */
    public String open(byte[] sealed) {
        if (sealed == null || sealed.length <= IV + TAG_BITS / 8 || sealed.length > 2048) return null;
        try {
            Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
            c.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, sealed, 0, IV));
            return new String(c.doFinal(sealed, IV, sealed.length - IV), StandardCharsets.UTF_8);
        } catch (GeneralSecurityException e) {
            return null;
        }
    }
}
