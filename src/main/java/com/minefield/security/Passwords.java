package com.minefield.security;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Băm mật khẩu bằng PBKDF2-HMAC-SHA256 với salt riêng; format có phiên bản để nâng cấp sau. */
public final class Passwords {
    private static final int ROUNDS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();
    private Passwords() {}

    public static String encode(char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        var encoder = Base64.getEncoder();
        return "v1:" + ROUNDS + ":" + encoder.encodeToString(salt) + ":" + encoder.encodeToString(derive(password, salt));
    }

    /** Kiểm tra bản ghi đúng định dạng và so sánh digest với thời gian so sánh độc lập nội dung. */
    public static boolean matches(char[] password, String encoded) throws GeneralSecurityException {
        String[] fields = encoded.split(":", -1);
        if (fields.length != 4 || !fields[0].equals("v1") || !fields[1].equals(Integer.toString(ROUNDS))) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(fields[2]);
            byte[] expected = Base64.getDecoder().decode(fields[3]);
            return salt.length == 16 && expected.length == 32 && MessageDigest.isEqual(expected, derive(password, salt));
        } catch (IllegalArgumentException malformed) {
            return false;
        }
    }

    /** Dấu phiên chỉ giữ SHA-256 của bản ghi đã băm, không giữ mật khẩu hoặc bản ghi PBKDF2. */
    public static byte[] sessionFingerprint(String encoded) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(encoded.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (java.security.NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException("SHA-256 unavailable", unavailable);
        }
    }

    /** Mã ngẫu nhiên 128 bit dành cho một lần khôi phục tài khoản. */
    public static String recoveryCode() {
        byte[] random = new byte[16];
        RANDOM.nextBytes(random);
        return HexFormat.of().withUpperCase().formatHex(random).replaceAll("(.{4})(?!$)", "$1-");
    }

    /** Chỉ lưu dấu SHA-256 của mã ngẫu nhiên, không lưu mã hiển thị. */
    public static String recoveryDigest(String code) {
        String normalized = code.replace("-", "").strip().toUpperCase(Locale.ROOT);
        if (!normalized.matches("[0-9A-F]{32}")) return null;
        return Base64.getEncoder().encodeToString(sessionFingerprint("recovery-code:v1:" + normalized));
    }

    private static byte[] derive(char[] password, byte[] salt) throws GeneralSecurityException {
        var spec = new PBEKeySpec(password, salt, ROUNDS, 256);
        try { return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(); }
        finally { spec.clearPassword(); }
    }
}
