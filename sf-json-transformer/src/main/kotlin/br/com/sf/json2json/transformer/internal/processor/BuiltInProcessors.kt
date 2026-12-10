package br.com.sf.json2json.transformer.internal.processor

import br.com.sf.json2json.transformer.Processor
import com.jayway.jsonpath.Configuration
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option

/** The processors the library ships with, reading paths with [configuration]. */
internal fun builtInProcessors(configuration: Configuration): List<Processor> {
    val lenient = configuration.addOptions(Option.SUPPRESS_EXCEPTIONS)
    return listOf(
        // The value at `path` becomes the whole document: `{"data": {...}}` → `{...}`.
        Processor.of(
            "UNWRAP",
            check = { args ->
                val path = compiled(args["path"])
                if (path?.isDefinite == true) null
                else "needs a 'path': one JSONPath to a single place"
            },
        ) { document, args ->
            val path = args["path"] as String
            val value = JsonPath.parse(document, lenient).read<Any?>(path)
            require(value is Map<*, *> || value is List<*>) {
                "there is no object or array at '$path'"
            }
            value
        },
        // Deletes every field or element each of `paths` matches; a path that matches nothing is
        // skipped.
        Processor.of(
            "REMOVE",
            check = { args ->
                val paths = args["paths"]
                when {
                    paths !is List<*> || paths.isEmpty() || paths.any { compiled(it) == null } ->
                        "needs 'paths': a list of JSONPaths"
                    paths.any { (it as String).trim() == "$" } ->
                        "cannot remove the whole document '$'"
                    else -> null
                }
            },
        ) { document, args ->
            val context = JsonPath.parse(document, lenient)
            (args["paths"] as List<*>).forEach { context.delete(it as String) }
            context.json()
        },
        // Drops the fields whose value is null, at any depth; list elements keep their positions.
        Processor.of("REMOVE_NULLS") { document, _ -> withoutNulls(document) as Any },
    )
}

private fun compiled(path: Any?): JsonPath? =
    (path as? String)?.let { runCatching { JsonPath.compile(it) }.getOrNull() }

private fun withoutNulls(value: Any?): Any? =
    when (value) {
        is Map<*, *> ->
            value.entries
                .filter { it.value != null }
                .associateTo(LinkedHashMap()) { it.key to withoutNulls(it.value) }
        is List<*> -> value.map(::withoutNulls)
        else -> value
    }
