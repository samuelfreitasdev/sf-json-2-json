package br.com.sf.json2json.transformer.api.components.validation

/** Utility class for scalar type validation. */
internal object ScalarTypeValidator {

    /** A JSON scalar: null, a number of any size, text or a boolean. */
    fun isScalar(srcValue: Any?): Boolean =
        srcValue == null ||
            srcValue is Number ||
            srcValue is String ||
            srcValue is Char ||
            srcValue is Boolean
}
