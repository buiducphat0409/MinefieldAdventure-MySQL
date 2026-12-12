package com.minefield.i18n;

import java.util.Locale;
import java.util.ResourceBundle;

/** Bundle gốc tiếng Việt, không theo ngôn ngữ mặc định của máy khi thiếu locale. */
public final class Messages {
    private Messages() {}

    public static ResourceBundle forLocale(Locale locale) {
        return ResourceBundle.getBundle("i18n.messages", locale,
                ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_DEFAULT));
    }
}
