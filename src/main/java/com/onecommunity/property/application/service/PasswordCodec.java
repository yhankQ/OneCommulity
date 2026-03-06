package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

@Component
public class PasswordCodec {

    public String hash(String plainText) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(plainText.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new BizException("HASH_ERROR", "sha-256 is unavailable");
        }
    }

    public boolean matches(String plainText, String hashed) {
        return hash(plainText).equalsIgnoreCase(hashed);
    }
}
