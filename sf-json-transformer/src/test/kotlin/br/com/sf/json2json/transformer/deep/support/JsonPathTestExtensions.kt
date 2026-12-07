package br.com.sf.json2json.transformer.deep.support

import com.jayway.jsonpath.DocumentContext
import com.jayway.jsonpath.JsonPath
import com.jayway.jsonpath.Option
import com.jayway.jsonpath.PathNotFoundException

private val INDEX = Regex("""\[(\d+)]""")

/** Reads [path], returning `null` instead of throwing when it does not exist. */
fun DocumentContext.find(path: String): Any? =
    try {
        read<Any?>(path)
    } catch (_: PathNotFoundException) {
        null
    }

fun DocumentContext.list(path: String): List<Any?> = read<List<Any?>>(path)

fun DocumentContext.numbers(path: String): List<Double> =
    list(path).map { (it as Number).toDouble() }

/** Every concrete path matched by [path], e.g. `$['bank']['regions'][0]['countries'][1]`. */
fun DocumentContext.concretePaths(path: String): List<String> =
    JsonPath.using(configuration().addOptions(Option.AS_PATH_LIST))
        .parse(json<Any?>())
        .read<List<String>>(path)

/** The array indexes of a concrete path, outermost first. */
fun indexesOf(concretePath: String): List<Int> =
    INDEX.findAll(concretePath).map { it.groupValues[1].toInt() }.toList()

operator fun <T> List<T>.component6(): T = this[5]
