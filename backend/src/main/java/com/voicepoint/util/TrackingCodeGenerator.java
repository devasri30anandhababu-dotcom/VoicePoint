package com.voicepoint.util;

import java.security.SecureRandom;

public final class TrackingCodeGenerator {
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();

    private TrackingCodeGenerator() {}

    public static String generateCode() {
        return "VP-" + segment(4) + "-" + segment(4);
    }

    public static String generateSecret() {
        return segment(6) + "-" + segment(6) + "-" + segment(6);
    }

    private static String segment(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
