package br.com.sf.json2json.transformer.api

/** What to do when a source path exists in the document but its value is an explicit `null`. */
enum class NullValuePolicy {
    /** Write `null` at the target path (default). */
    WRITE,

    /** Skip the mapping, as if the source path did not exist. */
    OMIT,
}
