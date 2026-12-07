package br.com.sf.json2json.transformer.api.components.validation

/** Utility class for scalar type validation. */
internal object ScalarTypeValidator {

    /** Set of scalar type names for validation. */
    private val SCALAR_TYPE_NAMES =
        setOf(
                Integer::class.java,
                Int::class.java,
                Boolean::class.java,
                Float::class.java,
                Double::class.java,
                String::class.java,
                java.lang.String::class.java,
                Char::class.java,
                Byte::class.java,
                Short::class.java,
                Long::class.java,
            )
            .map { it.simpleName.lowercase() }
            .toSet()

    /** Checks if a value is a scalar type. */
    fun isScalar(srcValue: Any?): Boolean {
        if (srcValue == null) return true
        val typeName = srcValue::class.java.simpleName.lowercase()
        return typeName in SCALAR_TYPE_NAMES
    }
}
