package br.com.sf.json2json.transformer

import java.text.MessageFormat
import java.util.ResourceBundle

/**
 * What went wrong, as a stable code. The readable message of each code is in the
 * `jsonpath_transformer_resource_bundle` resource bundle, under the code's name.
 */
enum class ErrorCode {
    // The spec, found by the validation before anything runs.

    /** The spec could not be read as a spec at all. */
    SPEC_NOT_READABLE,
    /** A source, target or operand path is not valid JSONPath. */
    INVALID_PATH,
    /** A target is neither a single place nor a list with wildcards. */
    TARGET_NOT_DEFINITE_OR_WILDCARD,
    /** A target with wildcards has a source that reads a single value. */
    WILDCARD_TARGET_WITHOUT_LIST_SOURCE,
    /** A target has more wildcards than its source. */
    TARGET_HAS_MORE_WILDCARDS,
    /** A target is the root or a list index, outside the output object. */
    TARGET_OUTSIDE_OBJECT,
    /** A mapping has neither a source nor a constant. */
    MISSING_SOURCE,
    /** A mapping has both a source and a constant. */
    CONSTANT_WITH_SOURCE,
    /** An operator name no operator has. */
    UNKNOWN_OPERATOR,
    /** An operator on a mapping without a source. */
    OPERATOR_WITHOUT_SOURCE,
    /** An operand on an operator that takes none. */
    UNARY_OPERATOR_WITH_OPERAND,
    /** A binary operator without its operand. */
    MISSING_OPERAND,
    /** An operand path has more wildcards than the source it is read along with. */
    OPERAND_HAS_MORE_WILDCARDS,
    /** Both `operand` and `operandPath` are set. */
    AMBIGUOUS_OPERAND,
    AMBIGUOUS_OPERATION,
    /** A constant or an operand that is an object or a list. */
    CONSTANT_NOT_SCALAR,
    INVALID_LOOKUP_NAME,
    LOOKUP_NAME_TOO_LONG,
    /** A mapping names a lookup the spec does not define. */
    UNKNOWN_LOOKUP,
    /** A pre- or post-processor name no processor has. */
    UNKNOWN_PROCESSOR,
    /** A processor's check refused the args of a step. */
    INVALID_PROCESSOR_ARGS,
    /**
     * A rule added with `JsonTransformer.Builder.rule` rejected the spec; it writes the
     * description.
     */
    RULE_FAILED,

    // A valid spec that cannot be applied to a given input, raised while transforming.

    /** The source holds a value that is neither a scalar, an object nor a list. */
    SOURCE_NOT_SCALAR,
    /** JsonPath could not read the source. */
    SOURCE_NOT_READABLE,
    /** An operator got a value of another type than the one it works on. */
    WRONG_VALUE_TYPE,
    /** An operator failed on its values, such as a division by zero. */
    OPERATION_FAILED,
    /** A processor rejected its document, or returned something other than a document. */
    PROCESSOR_FAILED,
    /** The target is below a value, or is an index into an object. */
    TARGET_NOT_WRITABLE,
    /** The target to write does not point to a single place. */
    TARGET_NOT_DEFINITE;

    /** The message of this code, with [params] in its `{0}`, `{1}`… placeholders. */
    internal fun message(vararg params: Any?): String =
        MessageFormat.format(bundle.getString(name), *params)

    /** A [TransformationException] with this code and its message filled in with [params]. */
    internal fun failure(vararg params: Any?, cause: Throwable? = null) =
        TransformationException(this, message(*params), cause)

    private companion object {
        val bundle: ResourceBundle =
            ResourceBundle.getBundle("jsonpath_transformer_resource_bundle")
    }
}
