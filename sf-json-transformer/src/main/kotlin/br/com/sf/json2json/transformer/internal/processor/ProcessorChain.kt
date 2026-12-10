package br.com.sf.json2json.transformer.internal.processor

import br.com.sf.json2json.core.transformer.model.ProcessorStep
import br.com.sf.json2json.transformer.Processor

/** The processors a spec can name, found by their name. */
internal class ProcessorRegistry(processors: List<Processor>) {

    private val byName = processors.associateBy { it.name }

    init {
        val repeated = processors.groupBy { it.name }.filterValues { it.size > 1 }.keys
        require(repeated.isEmpty()) { "Processor names must be unique, repeated: $repeated" }
    }

    /** The processor called [name], or `null` when there is none. */
    operator fun get(name: String): Processor? = byName[name]

    /** Every processor, in the order they were given. */
    val all: List<Processor>
        get() = byName.values.toList()

    /**
     * The steps of [calls] as a chain; every name must be known, as the spec validation checked.
     * [objectOnly] for the post-processors, whose result is the output of the transformation.
     */
    fun chain(calls: List<ProcessorStep>, objectOnly: Boolean) =
        ProcessorChain(calls.map { getValue(it.processor) to it.args }, objectOnly)

    private fun getValue(name: String) = checkNotNull(byName[name]) { "Unknown processor $name" }
}

/** Processors run one after the other, each on the document the previous one returned. */
internal class ProcessorChain(
    private val steps: List<Pair<Processor, Map<String, Any?>>>,
    private val objectOnly: Boolean,
) {
    fun run(document: Any): Any =
        steps.fold(document) { current, (processor, args) ->
            processor.apply(current, args, objectOnly)
        }
}
