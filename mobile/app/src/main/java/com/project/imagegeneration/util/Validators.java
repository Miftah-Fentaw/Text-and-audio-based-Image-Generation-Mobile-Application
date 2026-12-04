package com.project.imagegeneration.util;

import java.util.regex.Pattern;

public final class Validators {

    public static final int MIN_PASSWORD_LENGTH = 8;

    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s.]+(\\.[^@\\s.]+)+");

    private Validators() {
    }

    public static boolean isEmail(String text) {
        return EMAIL.matcher(text.trim()).matches();
    }

    public static boolean isLongEnough(String password) {
        return password.length() >= MIN_PASSWORD_LENGTH;
    }
}
