package com.shut.telegram.weblogin;

/** What the bot says while someone signs in to the website through it. */
final class WebLoginTexts {

    static final String OFFER = "🔐 ورود به سایت\n\nبرای ورود به سایت با همین حساب تلگرام، دکمه‌ی «دریافت کد» رو بزن.";
    static final String EXPIRED = "این لینک ورود منقضی شده یا استفاده شده. از سایت دوباره «ورود با تلگرام» رو بزن.";
    static final String TOO_MANY = "برای این ورود چند بار کد گرفتی. از سایت دوباره شروع کن.";
    static final String BUTTON = "📨 دریافت کد";
    private static final String WARNING = "\n\nاین کد رو فقط توی همون سایتی که خودت باز کردی وارد کن و برای هیچ‌کس نفرست.";

    private WebLoginTexts() {
    }

    static String code(String code) {
        return "🔑 کد ورود به سایت: " + code + "\n\nبرو توی سایت و این کد رو وارد کن." + WARNING;
    }

    static String usernameCode(String code) {
        return "🔑 کد ورود به سایت: " + code + "\n\nاگه خودت توی سایت نام کاربری تلگرامت رو وارد نکردی، این پیام رو نادیده بگیر." + WARNING;
    }
}
