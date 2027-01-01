package br.com.sf.json2json.transformer

import br.com.sf.json2json.core.transformer.api.EntityTransformerApi
import br.com.sf.json2json.core.transformer.model.MappingSpec
import br.com.sf.json2json.core.transformer.model.TracedTransformation
import br.com.sf.json2json.transformer.internal.operator.OperatorRegistry
import br.com.sf.json2json.transformer.internal.path.DirectPathManipulationService
import br.com.sf.json2json.transformer.internal.path.PathManipulationService
import br.com.sf.json2json.transformer.internal.processor.ProcessorRegistry
import br.com.sf.json2json.transformer.internal.processor.builtInProcessors
import br.com.sf.json2json.transformer.internal.run.LookupService
import br.com.sf.json2json.transformer.internal.run.SourceValueExtractor
import br.com.sf.json2json.transformer.internal.run.SpecRunner
import br.com.sf.json2json.transformer.internal.run.TransformationExecutor
import br.com.sf.json2json.transformer.internal.validation.builtInRules
import com.jayway.jsonpath.Configuration
import tools.jackson.core.StreamReadFeature
import tools.jackson.databind.DeserializationFeature

/**
 * The library's entry point: validates a spec into a [CompiledSpec], and transforms JSON with it.
 *
 * ```kotlin
 * val transformer = JsonTransformer()                // or JsonTransformer.builder()...build()
 * val spec = transformer.compile(model)              // validates once
 * val output = spec.transform(mapOf("a" to 1))       // run it on any number of inputs
 * ```
 *
 * [transform], [trace] and [validate] compile the spec on each call; keep the [CompiledSpec] to run
 * one spec many times. Thread-safe.
 */
class JsonTransformer private constructor(builder: Builder) : EntityTransformerApi {

    /** A transformer with the default options. */
    constructor() : this(Builder())

    private val configuration: Configuration = builder.configuration
    private val operatorRegistry = OperatorRegistry.builtIn + builder.operators
    private val processorRegistry =
        ProcessorRegistry(builtInProcessors(configuration) + builder.processors)
    private val rules: List<SpecRule> =
        builtInRules(operatorRegistry, processorRegistry) + builder.rules
    private val runner =
        SpecRunner(
            configuration,
            TransformationExecutor(
                SourceValueExtractor(),
                LookupService(),
                PathManipulationService(),
                builder.nullValuePolicy,
                operators = operatorRegistry,
            ),
            if (builder.directPathReading) DirectPathManipulationService()
            else PathManipulationService(),
        )

    /**
     * The operators a spec can name in `operation.operator`: the library's, then the ones added
     * with [Builder.operator]. A spec editor can offer them, with the type each one works on.
     */
    val operators: List<Operator>
        get() = operatorRegistry.all

    /**
     * The processors a spec can name in `preProcessors` and `postProcessors`: the library's, then
     * the ones added with [Builder.processor].
     */
    val processors: List<Processor>
        get() = processorRegistry.all

    /**
     * Validates [spec] and returns it ready to run.
     *
     * @throws SpecValidationException when the spec is invalid; its `errors` lists every problem.
     */
    fun compile(spec: MappingSpec): CompiledSpec {
        val errors = rules.flatMap { it.validate(spec) }
        if (errors.isNotEmpty()) throw SpecValidationException(errors)
        return CompiledSpec(spec, runner, configuration, processorRegistry)
    }

    /** Parses [spec], a spec as JSON text, and compiles it like the [MappingSpec] one. */
    fun compile(spec: String): CompiledSpec = compile(parse(spec))

    /** Compiles [spec] and transforms [input] (a `Map`, a `List` or JSON text) with it. */
    override fun transform(input: Any, spec: MappingSpec): Map<String, Any?> =
        compile(spec).transform(input)

    /** Compiles [spec] and traces the transformation of [input] with it. */
    override fun trace(input: Any, spec: MappingSpec): TracedTransformation =
        compile(spec).trace(input)

    /** Throws `SpecValidationException` when [spec] is invalid. */
    override fun validate(spec: MappingSpec) {
        compile(spec)
    }

    private fun parse(spec: String): MappingSpec =
        try {
            specReader.readValue<MappingSpec>(spec)
        } catch (ex: Exception) {
            val error = ValidationError.of(ErrorCode.SPEC_NOT_READABLE, ex.message)
            throw SpecValidationException(listOf(error), ex)
        }

    /** Options for a [JsonTransformer]. */
    class Builder internal constructor() {
        internal var configuration: Configuration =
            DefaultJsonPathConfiguration.configurationDefault()
        internal var nullValuePolicy: NullValuePolicy = NullValuePolicy.WRITE
        internal var directPathReading: Boolean = false
        internal val operators = mutableListOf<Operator>()
        internal val rules = mutableListOf<SpecRule>()
        internal val processors = mutableListOf<Processor>()

        /**
         * The JsonPath configuration used to read inputs; start from
         * [DefaultJsonPathConfiguration.configurationDefault].
         */
        fun configuration(configuration: Configuration) = apply {
            this.configuration = configuration
        }

        /**
         * What to do with a source that is an explicit `null`; [NullValuePolicy.WRITE] by default.
         */
        fun nullValuePolicy(policy: NullValuePolicy) = apply { nullValuePolicy = policy }

        /**
         * A prototype, off by default: reads simple wildcard paths (`$.a[*].b`) by walking the
         * input, which allocates less. The output is meant to be the same.
         */
        fun directPathReading(enabled: Boolean) = apply { directPathReading = enabled }

        /**
         * Adds [operator] to the built-in ones, for specs to name. Its name must differ from every
         * other operator's, or [build] throws `IllegalArgumentException`.
         */
        fun operator(operator: Operator) = apply { operators += operator }

        /**
         * Adds [processor], for specs to name in their `preProcessors` and `postProcessors`. Its
         * name must differ from every other processor's, or [build] throws
         * `IllegalArgumentException`.
         */
        fun processor(processor: Processor) = apply { processors += processor }

        /** Adds [rule] to the built-in rules; it runs after them on every `compile`. */
        fun rule(rule: SpecRule) = apply { rules += rule }

        fun build(): JsonTransformer = JsonTransformer(this)
    }

    companion object {
        /** Starts a [JsonTransformer] with options other than the defaults. */
        @JvmStatic fun builder(): Builder = Builder()
    }
}

/**
 * Reads spec text. A name given twice in the same object is an error, not "the last one wins", so a
 * lookup defined twice is never dropped without a word; so is a field the spec format does not
 * have, such as a misspelled one or one from an older format.
 */
private val specReader =
    DefaultJsonPathConfiguration.objectMapperDefault()
        .readerFor(MappingSpec::class.java)
        .with(StreamReadFeature.STRICT_DUPLICATE_DETECTION)
        .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
