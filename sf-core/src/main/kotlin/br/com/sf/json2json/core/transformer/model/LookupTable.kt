package br.com.sf.json2json.core.transformer.model

/**
 * Translates source values: a value whose text is a key of [tableData] is replaced by that key's
 * value, which can be any JSON value. A value that is not a key is kept as it is.
 */
data class LookupTable
@JvmOverloads
constructor(val tableName: String, val tableData: Map<String, Any?> = emptyMap())
