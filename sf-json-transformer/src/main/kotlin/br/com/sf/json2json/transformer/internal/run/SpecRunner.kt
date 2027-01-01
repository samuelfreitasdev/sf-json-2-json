package br.com.sf.json2json.transformer.internal.run

import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.MappingTrace
import br.com.sf.json2json.core.transformer.model.TracedWrite
import br.com.sf.json2json.transformer.TransformationException
import br.com.sf.json2json.transformer.internal.path.PathManipulationService
import br.com.sf.json2json.transformer.internal.run.CompiledMapping.Kind
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/** Runs the mappings of a compiled spec over one input, all writing into one output document. */
internal class SpecRunner(
    configuration: Configuration,
    private val executor: TransformationExecutor,
    private val paths: PathManipulationService = PathManipulationService(),
) {
    private val configuration = configuration.addOptions(Option.SUPPRESS_EXCEPTIONS)

    /**
     * Applies [runOrder] to [document], an object or a list already parsed. With [trace], also
     * records what each mapping read and wrote, in spec order.
     */
    fun run(
        document: Any,
        model: MappingSpec,
        runOrder: List<CompiledMapping>,
        trace: MutableList<MappingTrace>?,
    ): Map<String, Any?> {
        val input = JsonPath.parse(document, configuration)
        val output = JsonPath.parse(linkedMapOf<String, Any?>(), configuration)

        val traces = runOrder.map { compiled ->
            val writes = trace?.let { mutableListOf<TracedWrite>() }
            val mapping = compiled.mapping
            try {
                when (compiled.kind) {
                    Kind.LIST_FILL -> executor.fillList(mapping, output, writes)
                    Kind.WILDCARD_EXPANSION ->
                        paths.expand(mapping, input).forEach {
                            executor.executeTransformation(
                                it,
                                output,
                                configuration,
                                input,
                                model,
                                writes,
                            )
                        }
                    Kind.SINGLE ->
                        executor.executeTransformation(
                            compiled.prepared!!,
                            output,
                            configuration,
                            input,
                            model,
                            writes,
                        )
                }
            } catch (failure: TransformationException) {
                throw failure.inMapping(compiled.index)
            }
            MappingTrace(compiled.index, writes.orEmpty())
        }

        trace?.addAll(traces.sortedBy { it.index })
        return output.json()
    }
}
