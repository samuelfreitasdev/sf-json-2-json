package br.com.sf.json2json.services

import br.com.sf.json2json.core.transformer.model.MappingSpec

/** Compiles a specification once, to run it on many inputs. */
fun interface SpecCompiler {
    /** Validates [spec] and returns it ready to run; throws the engine's error if invalid. */
    fun compile(spec: MappingSpec): CompiledTransformation
}

/** A compiled specification. Thread-safe. */
fun interface CompiledTransformation {
    fun run(input: Any): Map<String, Any?>
}
