package br.com.sf.json2json.transformer.api.domain.exception

import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * What went wrong, as a stable code. The readable message of each code is in the
 * `jsonpath_transformer_resource_bundle` resource bundle, under the code's name.
 */
enum class ErrorCode {
    /** The spec could not be read as a spec at all. */
    INVALID_SPEC,
    INVALID_JSON_PATH,
    PATH_NEITHER_DEFINITE_NOR_WILDCARD_ARRAY,
    INVALID_WILDCARD_ARRAY_MAPPING,
    TARGET_HAS_MORE_WILDCARDS,
    NO_SOURCE_VALUE_FOR_MAPPING,
    INVALID_OPERATOR,
    INVALID_OPERATOR_WITH_SRC_NULL,
    INVALID_UNARY_OPERATOR,
    MISSING_OPERATOR,
    NULL_ADDITIONAL_TRANSFORM,
    MISSING_OPERAND_FOR_BINARY_OPERATOR,
    INVALID_ADDITIONAL_TRANSFORM,
    INVALID_CONSTANT_NOT_SCALAR,
    MISSING_TABLE_NAME,
    INVALID_TABLE_NAME,
    TABLE_NAME_TOO_LONG,
    DUPLICATE_TABLE_NAME,
    INVALID_LOOKUP_TABLE_REF,
    // Raised while transforming, by a valid spec on a given input.
    SOURCE_NOT_SCALAR,
    SOURCE_NOT_READABLE,
    INVALID_OPERATOR_FOR_TYPE,
    TARGET_NOT_WRITABLE,
    TARGET_NOT_DEFINITE;

    /** The message of this code, with [params] in its `{0}`, `{1}`… placeholders. */
    internal fun message(vararg params: Any?): String =
        MessageFormat.format(bundle.getString(name), *params)

    private companion object {
        val bundle: ResourceBundle =
            ResourceBundle.getBundle("jsonpath_transformer_resource_bundle")
    }
}
