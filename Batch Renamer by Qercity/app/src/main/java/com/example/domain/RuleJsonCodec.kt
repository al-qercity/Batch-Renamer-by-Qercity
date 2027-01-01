package com.example.domain

import org.json.JSONArray
import org.json.JSONObject

/**
 * Serializes and deserializes ordered rule lists using Android's built-in org.json classes
 * so no extra reflection or network libraries are needed.
 */
object RuleJsonCodec {

    fun encode(rules: List<RenameRule>): String {
        val array = JSONArray()
        for (rule in rules) {
            val obj = JSONObject()
            obj.put("id", rule.id)
            obj.put("enabled", rule.isEnabled)
            when (rule) {
                is RenameRule.ReplaceName -> {
                    obj.put("type", "replace_name")
                    obj.put("newName", rule.newName)
                    obj.put("addNumbering", rule.addNumbering)
                    obj.put("start", rule.start)
                    obj.put("step", rule.step)
                    obj.put("padding", rule.padding)
                    obj.put("separator", rule.separator)
                }
                is RenameRule.Prefix -> {
                    obj.put("type", "prefix")
                    obj.put("text", rule.text)
                }
                is RenameRule.Suffix -> {
                    obj.put("type", "suffix")
                    obj.put("text", rule.text)
                }
                is RenameRule.FindReplace -> {
                    obj.put("type", "find_replace")
                    obj.put("find", rule.find)
                    obj.put("replace", rule.replace)
                    obj.put("useRegex", rule.useRegex)
                    obj.put("caseSensitive", rule.caseSensitive)
                    obj.put("replaceAll", rule.replaceAll)
                }
                is RenameRule.AutoNumber -> {
                    obj.put("type", "auto_number")
                    obj.put("start", rule.start)
                    obj.put("step", rule.step)
                    obj.put("padding", rule.padding)
                    obj.put("separator", rule.separator)
                    obj.put("position", rule.position.name)
                }
                is RenameRule.CaseChange -> {
                    obj.put("type", "case")
                    obj.put("mode", rule.mode.name)
                    obj.put("applyToExtension", rule.applyToExtension)
                }
                is RenameRule.RemoveChars -> {
                    obj.put("type", "remove_chars")
                    obj.put("characters", rule.characters)
                    obj.put("preset", rule.preset.name)
                }
                is RenameRule.TrimSpaces -> {
                    obj.put("type", "trim_spaces")
                    obj.put("trimEdges", rule.trimEdges)
                    obj.put("collapseMultiple", rule.collapseMultiple)
                    obj.put("replaceWith", rule.replaceWith)
                }
                is RenameRule.InsertDate -> {
                    obj.put("type", "insert_date")
                    obj.put("source", rule.source.name)
                    obj.put("pattern", rule.pattern)
                    obj.put("separator", rule.separator)
                    obj.put("position", rule.position.name)
                }
                is RenameRule.ChangeExtension -> {
                    obj.put("type", "extension")
                    obj.put("newExtension", rule.newExtension)
                    obj.put("lowerCaseOnly", rule.lowerCaseOnly)
                }
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun decode(json: String): List<RenameRule> {
        if (json.isBlank()) return emptyList()
        val array = runCatching { JSONArray(json) }.getOrNull() ?: return emptyList()
        val result = ArrayList<RenameRule>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("id").ifBlank { newRuleId() }
            val enabled = obj.optBoolean("enabled", true)
            val rule = when (obj.optString("type")) {
                "replace_name" -> RenameRule.ReplaceName(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    newName = obj.optString("newName"),
                    addNumbering = obj.optBoolean("addNumbering", true),
                    start = obj.optInt("start", 1),
                    step = obj.optInt("step", 1),
                    padding = obj.optInt("padding", 2),
                    separator = obj.optString("separator", "_")
                )
                "prefix" -> RenameRule.Prefix(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    text = obj.optString("text")
                )
                "suffix" -> RenameRule.Suffix(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    text = obj.optString("text")
                )
                "find_replace" -> RenameRule.FindReplace(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    find = obj.optString("find"),
                    replace = obj.optString("replace"),
                    useRegex = obj.optBoolean("useRegex", false),
                    caseSensitive = obj.optBoolean("caseSensitive", false),
                    replaceAll = obj.optBoolean("replaceAll", true)
                )
                "auto_number" -> RenameRule.AutoNumber(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    start = obj.optInt("start", 1),
                    step = obj.optInt("step", 1),
                    padding = obj.optInt("padding", 2),
                    separator = obj.optString("separator", "_"),
                    position = runCatching {
                        RulePosition.valueOf(obj.optString("position", RulePosition.SUFFIX.name))
                    }.getOrDefault(RulePosition.SUFFIX)
                )
                "case" -> RenameRule.CaseChange(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    mode = runCatching {
                        CaseMode.valueOf(obj.optString("mode", CaseMode.TITLE.name))
                    }.getOrDefault(CaseMode.TITLE),
                    applyToExtension = obj.optBoolean("applyToExtension", false)
                )
                "remove_chars" -> RenameRule.RemoveChars(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    characters = obj.optString("characters"),
                    preset = runCatching {
                        RemovePreset.valueOf(obj.optString("preset", RemovePreset.CUSTOM.name))
                    }.getOrDefault(RemovePreset.CUSTOM)
                )
                "trim_spaces" -> RenameRule.TrimSpaces(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    trimEdges = obj.optBoolean("trimEdges", true),
                    collapseMultiple = obj.optBoolean("collapseMultiple", true),
                    replaceWith = obj.optString("replaceWith")
                )
                "insert_date" -> RenameRule.InsertDate(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    source = runCatching {
                        DateSource.valueOf(obj.optString("source", DateSource.FILE_MODIFIED.name))
                    }.getOrDefault(DateSource.FILE_MODIFIED),
                    pattern = obj.optString("pattern", "yyyy-MM-dd"),
                    separator = obj.optString("separator", "_"),
                    position = runCatching {
                        RulePosition.valueOf(obj.optString("position", RulePosition.PREFIX.name))
                    }.getOrDefault(RulePosition.PREFIX)
                )
                "extension" -> RenameRule.ChangeExtension(
                    id = id,
                    isEnabled = enabled,
                    isExpanded = false,
                    newExtension = obj.optString("newExtension"),
                    lowerCaseOnly = obj.optBoolean("lowerCaseOnly", false)
                )
                else -> null
            }
            if (rule != null) result.add(rule)
        }
        return result
    }
}
