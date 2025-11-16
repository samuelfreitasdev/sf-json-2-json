package br.com.sf.json2json.transformer.api.components.services

import br.com.sf.json2json.core.transformer.model.PathMapping

/** Handles path manipulation operations like wildcard expansion. */
class PathManipulationService {

    fun expandArrayPaths(srcPath: String, dstPath: String): List<PathMapping> {
        val srcPathTrimmed = srcPath.replace("\\s".toRegex(), "")
        val dstPathTrimmed = dstPath.replace("\\s".toRegex(), "")

        return listOf(PathMapping(source = srcPathTrimmed, target = dstPathTrimmed))
    }

    fun replaceWildCardWith(target: String, index: Int): String {
        return target.replace("[*]", "[$index]")
    }
}
