package br.com.sf.json2json.transformer.internal.validation

import br.com.sf.json2json.transformer.ErrorCode
import br.com.sf.json2json.transformer.SpecRule
import br.com.sf.json2json.transformer.ValidationError
import br.com.sf.json2json.transformer.internal.processor.ProcessorRegistry

/** Checks a spec's pre- and post-processors: known names, and args their check accepts. */
internal fun processorRule(processors: ProcessorRegistry) = SpecRule { spec ->
    (spec.preProcessors + spec.postProcessors).mapNotNull { call ->
        val processor =
            processors[call.processor]
                ?: return@mapNotNull ValidationError.of(ErrorCode.UNKNOWN_PROCESSOR, call.processor)
        processor.refusal(call.args)?.let {
            ValidationError.of(ErrorCode.INVALID_PROCESSOR_ARGS, call.processor, it)
        }
    }
}
