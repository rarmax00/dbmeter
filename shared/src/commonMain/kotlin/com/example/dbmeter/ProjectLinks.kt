package com.example.dbmeter

internal object UrlEncoding {
    private const val HEX = "0123456789ABCDEF"

    /** Відсоткове кодування в UTF-8 (для параметрів URL). */
    fun encode(text: String): String {
        val builder = StringBuilder()
        for (byte in text.encodeToByteArray()) {
            val value = byte.toInt() and 0xFF
            val ch = value.toChar()
            if (ch in 'A'..'Z' || ch in 'a'..'z' || ch in '0'..'9' ||
                ch == '-' || ch == '_' || ch == '.' || ch == '~'
            ) {
                builder.append(ch)
            } else {
                builder.append('%').append(HEX[value shr 4]).append(HEX[value and 0x0F])
            }
        }
        return builder.toString()
    }
}

internal object ProjectLinks {
    /** ЗАМІНИ, якщо твій нік на GitHub чи назва репозиторію інші. */
    const val REPO = "https://github.com/rarmax00/dbmeter"

    /** Форма заявки на додавання моделі з уже вписаною назвою. */
    fun suggestHeadphoneUrl(model: String): String {
        val cleaned = model.trim().take(80)
        return "$REPO/issues/new?template=add-headphone.yml" +
                "&title=${UrlEncoding.encode("Add: $cleaned")}" +
                "&model=${UrlEncoding.encode(cleaned)}"
    }
}