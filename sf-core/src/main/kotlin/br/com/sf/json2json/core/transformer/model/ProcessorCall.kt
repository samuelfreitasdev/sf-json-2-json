package br.com.sf.json2json.core.transformer.model

/**
 * A step of a spec's `preProcessors` or `postProcessors`: the name of a [processor] the transformer
 * knows, and the [args] it is given.
 */
data class ProcessorCall
@JvmOverloads
constructor(val processor: String, val args: Map<String, Any?> = emptyMap())
