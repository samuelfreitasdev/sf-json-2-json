package br.com.sf.json2json.transformer.depth.support

import br.com.sf.json2json.core.transformer.model.PathMapping
import io.kotest.property.Arb
import io.kotest.property.arbitrary.arbitrary
import io.kotest.property.arbitrary.boolean
import io.kotest.property.arbitrary.int
import io.kotest.property.arbitrary.long
import kotlin.random.Random

/**
 * Lists nested to any depth, and paths that walk them, for tests that must hold at every depth.
 *
 * A tree is the list under `data`: each element has an `id` and, above the last level, its children
 * in `c` (possibly empty). `$.data[*].c[1].c[*].id` reads the ids of the third level.
 */
object NestedLists {

    /** One list level of a path: every element (`[*]`) or the one at a fixed index (`[n]`). */
    sealed interface Step {
        val text: String
    }

    data object All : Step {
        override val text = "[*]"
    }

    data class At(val index: Int) : Step {
        override val text = "[$index]"
    }

    /** An input tree and a path through it, as deep as the tree. */
    data class Case(val data: List<Map<String, Any?>>, val steps: List<Step>) {
        val depth: Int
            get() = steps.size

        /**
         * The path with at least one wildcard: without one it is a single place, which a constant
         * creates like any definite target and a list target cannot take as a source.
         */
        val listSteps: List<Step>
            get() = if (All in steps) steps else listOf(All) + steps.drop(1)

        override fun toString() = "depth $depth, path ${path("$.data", steps, "id")}"
    }

    /**
     * Trees 1 to [maxDepth] levels deep, with 0 to 2 children per element, and a path that picks
     * every element or a fixed index (0 to 2, so sometimes missing) at each level.
     */
    fun cases(maxDepth: Int = 10): Arb<Case> = arbitrary {
        val depth = Arb.int(1..maxDepth).bind()
        val steps = List(depth) { if (Arb.boolean().bind()) All else At(Arb.int(0..2).bind()) }
        // The tree's shape comes from a seed, so a failure still shrinks its depth and path.
        val shape = Random(Arb.long().bind())

        fun level(level: Int, prefix: String): List<Map<String, Any?>> =
            List(shape.nextInt(0, 3)) { i ->
                val id = "$prefix$i"
                if (level == depth) mapOf("id" to id)
                else mapOf("id" to id, "c" to level(level + 1, "$id-"))
            }

        Case(level(1, ""), steps)
    }

    /** A tree with [width] children per element, [depth] levels deep. */
    fun full(depth: Int, width: Int = 2): List<Map<String, Any?>> {
        fun level(level: Int, prefix: String): List<Map<String, Any?>> =
            List(width) { i ->
                val id = "$prefix$i"
                if (level == depth) mapOf("id" to id)
                else mapOf("id" to id, "c" to level(level + 1, "$id-"))
            }
        return level(1, "")
    }

    /** `$.data[*].c[1].id` for [root] `$.data`, [steps] `[*]`, `[1]` and [leaf] `id`. */
    fun path(root: String, steps: List<Step>, leaf: String): String =
        root +
            steps.withIndex().joinToString("") { (i, step) ->
                (if (i > 0) ".c" else "") + step.text
            } +
            ".$leaf"

    /** Copies every id of a [depth]-level tree from `$.data` to the same place under `$.out`. */
    fun copyIds(depth: Int): List<PathMapping> =
        (1..depth).map { level ->
            val all = List(level) { All }
            PathMapping(path("$.data", all, "id"), path("$.out", all, "id"))
        }

    /**
     * Reference for a constant that fills a list: a copy of [output] with [field] = [value] in each
     * element [steps] reach under `out`, creating nothing on the way.
     */
    fun fill(output: Map<String, Any?>, steps: List<Step>, field: String, value: Any?) =
        deepCopy(output).also { copy ->
            @Suppress("UNCHECKED_CAST")
            fun walk(list: Any?, level: Int) {
                if (list !is List<*>) return
                for (element in select(list, steps[level])) {
                    element as MutableMap<String, Any?>
                    if (level == steps.lastIndex) element[field] = value
                    else walk(element["c"], level + 1)
                }
            }
            walk(copy["out"], 0)
        }

    /**
     * Reference for a source path: the ids [steps] reach in [data], in document order, each with
     * the indexes its wildcards matched.
     */
    fun read(data: List<Map<String, Any?>>, steps: List<Step>): List<Pair<List<Int>, Any?>> {
        val found = mutableListOf<Pair<List<Int>, Any?>>()
        fun walk(list: Any?, level: Int, indexes: List<Int>) {
            if (list !is List<*>) return
            val chosen =
                when (val step = steps[level]) {
                    All -> list.indices.toList()
                    is At -> listOf(step.index).filter { it < list.size }
                }
            for (i in chosen) {
                val element = list[i] as Map<*, *>
                val matched = if (steps[level] == All) indexes + i else indexes
                if (level == steps.lastIndex) found += matched to element["id"]
                else walk(element["c"], level + 1, matched)
            }
        }
        walk(data, 0, emptyList())
        return found
    }

    private fun select(list: List<*>, step: Step): List<Any?> =
        when (step) {
            All -> list
            is At -> listOfNotNull(list.getOrNull(step.index))
        }

    @Suppress("UNCHECKED_CAST")
    private fun deepCopy(value: Map<String, Any?>): MutableMap<String, Any?> =
        value.mapValuesTo(LinkedHashMap()) { (_, v) -> copyAny(v) }

    @Suppress("UNCHECKED_CAST")
    private fun copyAny(value: Any?): Any? =
        when (value) {
            is Map<*, *> -> deepCopy(value as Map<String, Any?>)
            is List<*> -> value.mapTo(ArrayList()) { copyAny(it) }
            else -> value
        }
}
