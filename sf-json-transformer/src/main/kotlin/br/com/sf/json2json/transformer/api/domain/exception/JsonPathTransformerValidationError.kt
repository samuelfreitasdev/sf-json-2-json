package br.com.sf.json2json.transformer.api.domain.exception

import java.text.MessageFormat
import java.util.*

/**
 * A spec error of this library. [errorCode] is one of the constants below, and the description
 * comes from the `jsonpath_transformer_resource_bundle` resource bundle.
 */
class JsonPathTransformerValidationError : ValidationError {
    constructor(errorCode: String?) : super(errorCode!!, mybundle)

    constructor(errorCode: String?, vararg params: Any?) : super(errorCode!!, mybundle, *params)

    /** The error codes, which are also the keys of their messages in [BUNDLE]. */
    companion object {
        /** Name of the resource bundle holding the messages. */
        const val BUNDLE: String = "jsonpath_transformer_resource_bundle"
        const val INVALID_LOOKUP_TABLE_REF: String = "INVALID_LOOKUP_TABLE_REF"

        const val NULL_QUERY_RESULT: String = "NULL_QUERY_RESULT"
        const val INTERNAL_ERROR: String = "INTERNAL_ERROR"
        const val NULL_PARAMETER: String = "NULL_PARAMETER"
        const val SOURCE_NOT_SCALAR: String = "SOURCE_NOT_SCALAR"
        const val SOURCE_NOT_READABLE: String = "SOURCE_NOT_READABLE"
        const val PATH_NEITHER_DEFINITE_NOR_WILDCARD_ARRAY: String =
            "PATH_NEITHER_DEFINITE_NOR_WILDCARD_ARRAY"
        const val INVALID_JSON_PATH: String = "INVALID_JSON_PATH"
        const val INVALID_JSON_OBJECT: String = "INVALID_JSON_OBJECT"
        const val INVALID_WILDCARD_ARRAY_MAPPING: String = "INVALID_WILDCARD_ARRAY_MAPPING"
        const val TARGET_HAS_MORE_WILDCARDS: String = "TARGET_HAS_MORE_WILDCARDS"
        const val MISSING_TABLE_NAME: String = "MISSING_TABLE_NAME"
        const val MISSING_TABLE_DATA: String = "MISSING_TABLE_DATA"
        const val UNSUPPORTED_OPERATION: String = "UNSUPPORTED_OPERATION"
        const val NO_SOURCE_VALUE_FOR_MAPPING: String = "NO_SOURCE_VALUE_FOR_MAPPING"
        const val MISSING_TARGET_PATH_FOR_MAPPING: String = "MISSING_TARGET_PATH_FOR_MAPPING"
        const val AMBIGUOUS_ADDITIONAL_TRANSFORM: String = "AMBIGUOUS_ADDITIONAL_TRANSFORM"
        const val INVALID_OPERATOR_NULL_SRC_PATH: String = "INVALID_OPERATOR_NULL_SRC_PATH"
        const val MISSING_OPERATOR: String = "MISSING_OPERATOR"
        const val INVALID_UNARY_OPERATOR: String = "INVALID_UNARY_OPERATOR"
        const val INVALID_BINARY_OPERATOR: String = "INVALID_BINARY_OPERATOR"
        const val INVALID_OPERATOR_FOR_TYPE: String = "INVALID_OPERATOR_FOR_TYPE"
        const val NULL_SOURCE: String = "NULL_SOURCE"
        const val TARGET_NOT_WRITABLE: String = "TARGET_NOT_WRITABLE"
        const val TARGET_NOT_DEFINITE: String = "TARGET_NOT_DEFINITE"
        const val NULL_TARGET: String = "NULL_TARGET"
        const val INVALID_OPERATOR: String = "INVALID_OPERATOR"
        const val INVALID_CONSTANT_NOT_SCALAR: String = "INVALID_CONSTANT_NOT_SCALAR"
        const val NULL_ADDITIONAL_TRANSFORM: String = "NULL_ADDITIONAL_TRANSFORM"
        const val INVALID_ADDITIONAL_TRANSFORM: String = "INVALID_ADDITIONAL_TRANSFORM"
        const val MISSING_OPERAND_FOR_BINARY_OPERATOR: String =
            "MISSING_OPERAND_FOR_BINARY_OPERATOR"
        const val INVALID_OPERATOR_WITH_SRC_NULL: String = "INVALID_OPERATOR_WITH_SRC_NULL"
        const val INVALID_TABLE_NAME: String = "INVALID_TABLE_NAME"
        const val TABLE_NAME_TOO_LONG: String = "TABLE_NAME_TOO_LONG"
        const val DUPLICATE_TABLE_NAME: String = "DUPLICATE_TABLE_NAME"

        private val mybundle: ResourceBundle = ResourceBundle.getBundle(BUNDLE)

        /** The message for [errorCode], with [params] in its `{0}`, `{1}`… placeholders. */
        fun getStringFromBundle(errorCode: String, vararg params: Any?): String {
            val str = mybundle.getString(errorCode)
            return MessageFormat.format(str, *params)
        }

        /** The message for [errorCode], as written in the bundle. */
        fun getStringFromBundle(errorCode: String): String {
            return mybundle.getString(errorCode)
        }
    }
}
