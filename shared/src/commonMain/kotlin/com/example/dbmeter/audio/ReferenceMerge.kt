package com.example.dbmeter.audio

/** Перевірка й об'єднання записів довідника. Окремо від платформ, щоб її покривали тести. */
object ReferenceMerge {
    private const val MAX_TEXT = 80
    private const val MAX_SOURCE = 300
    private const val MAX_ALIASES = 10

    /** Ті самі межі, що й у ручному введенні; NaN теж відкидається. */
    fun isValid(spec: ReferenceHeadphoneSpec): Boolean {
        if (spec.name.isBlank() || spec.name.length > MAX_TEXT) return false
        if (spec.source.length > MAX_SOURCE) return false
        if (spec.aliases.size > MAX_ALIASES || spec.aliases.any { it.length > MAX_TEXT }) return false
        val sensitivity = spec.sensitivityDb
        val impedance = spec.impedanceOhms
        if (!(sensitivity >= 70f && sensitivity <= 140f)) return false
        if (!(impedance > 0f && impedance <= 1000f)) return false
        return true
    }

    fun key(spec: ReferenceHeadphoneSpec): String =
        ReferenceSearch.normalize(spec.name) + "|" + spec.connectionType.name

    /** Завантажене перекриває вбудоване з тією самою назвою й типом; решта зберігається. */
    fun merge(
        bundled: List<ReferenceHeadphoneSpec>,
        downloaded: List<ReferenceHeadphoneSpec>
    ): List<ReferenceHeadphoneSpec> {
        val result = LinkedHashMap<String, ReferenceHeadphoneSpec>()
        bundled.forEach { result[key(it)] = it }
        downloaded.forEach { result[key(it)] = it }
        return result.values.toList()
    }

    fun countNew(
        before: List<ReferenceHeadphoneSpec>,
        after: List<ReferenceHeadphoneSpec>
    ): Int {
        val known = before.map { key(it) }.toSet()
        return after.count { key(it) !in known }
    }
}