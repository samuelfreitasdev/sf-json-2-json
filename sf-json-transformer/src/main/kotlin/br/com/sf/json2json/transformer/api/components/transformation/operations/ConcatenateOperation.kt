@file:Suppress("standard:filename")

package br.com.sf.json2json.transformer.api.components.transformation.operations

/** String operations */
internal class ConcatenateOperation : BinaryOperation {
    override fun execute(firstValue: Any?, secondValue: Any?): Any {
        val first = firstValue?.toString() ?: ""
        val second = secondValue?.toString() ?: ""
        return first + second
    }
}
