package com.example.data

import com.example.model.ChecklistItem
import com.example.model.MimicIconAction
import com.example.model.MimicModule
import com.example.model.MimicTab
import com.example.model.ModuleType
import com.example.model.ToggleOption
import org.json.JSONArray
import org.json.JSONObject

object MimicJsonCodec {

    fun encodeActions(actions: List<MimicIconAction>): String {
        val arr = JSONArray()
        actions.forEach { action ->
            arr.put(JSONObject().apply {
                put("id", action.id)
                put("label", action.label)
                put("iconKey", action.iconKey)
                put("isVisible", action.isVisible)
            })
        }
        return arr.toString()
    }

    fun decodeActions(raw: String): List<MimicIconAction> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                MimicIconAction(
                    id = obj.optString("id", "act_$i"),
                    label = obj.optString("label", "Action"),
                    iconKey = obj.optString("iconKey", "search"),
                    isVisible = obj.optBoolean("isVisible", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeTabs(tabs: List<MimicTab>): String {
        val arr = JSONArray()
        tabs.forEach { tab ->
            arr.put(JSONObject().apply {
                put("id", tab.id)
                put("label", tab.label)
                put("iconKey", tab.iconKey)
                put("isVisible", tab.isVisible)
            })
        }
        return arr.toString()
    }

    fun decodeTabs(raw: String): List<MimicTab> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                MimicTab(
                    id = obj.optString("id", "tab_$i"),
                    label = obj.optString("label", "Main"),
                    iconKey = obj.optString("iconKey", "home"),
                    isVisible = obj.optBoolean("isVisible", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    fun encodeModules(modules: List<MimicModule>): String {
        val arr = JSONArray()
        modules.forEach { m ->
            arr.put(JSONObject().apply {
                put("id", m.id)
                put("tabId", m.tabId)
                put("type", m.type.name)
                put("title", m.title)
                put("subtitle", m.subtitle)
                put("iconKey", m.iconKey)
                put("isVisible", m.isVisible)
                put("counterValue", m.counterValue)
                put("counterStep", m.counterStep)
                put("counterUnit", m.counterUnit)
                put("timerTotalSeconds", m.timerTotalSeconds)
                put("timerRemainingSeconds", m.timerRemainingSeconds)
                put("noteContent", m.noteContent)
                put("actionKind", m.actionKind)
                put("actionData", m.actionData)
                put("calcExpression", m.calcExpression)
                put("calcResult", m.calcResult)
                put("aiPersona", m.aiPersona)
                put("aiLastReply", m.aiLastReply)
                put("webUrl", m.webUrl)
                put("hideCssSelectors", m.hideCssSelectors)
                put("checklistItems", JSONArray().apply {
                    m.checklistItems.forEach { item ->
                        put(JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("isChecked", item.isChecked)
                        })
                    }
                })
                put("toggleOptions", JSONArray().apply {
                    m.toggleOptions.forEach { opt ->
                        put(JSONObject().apply {
                            put("id", opt.id)
                            put("label", opt.label)
                            put("isEnabled", opt.isEnabled)
                        })
                    }
                })
            })
        }
        return arr.toString()
    }

    fun decodeModules(raw: String): List<MimicModule> {
        if (raw.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val typeName = obj.optString("type", ModuleType.INFO_CARD.name)
                val moduleType = ModuleType.entries.firstOrNull { it.name == typeName } ?: ModuleType.INFO_CARD
                val checklistArr = obj.optJSONArray("checklistItems") ?: JSONArray()
                val checklist = (0 until checklistArr.length()).map { j ->
                    val cObj = checklistArr.getJSONObject(j)
                    ChecklistItem(
                        id = cObj.optString("id", "chk_${i}_$j"),
                        text = cObj.optString("text", ""),
                        isChecked = cObj.optBoolean("isChecked", false)
                    )
                }
                val togglesArr = obj.optJSONArray("toggleOptions") ?: JSONArray()
                val toggles = (0 until togglesArr.length()).map { j ->
                    val tObj = togglesArr.getJSONObject(j)
                    ToggleOption(
                        id = tObj.optString("id", "tog_${i}_$j"),
                        label = tObj.optString("label", ""),
                        isEnabled = tObj.optBoolean("isEnabled", false)
                    )
                }
                MimicModule(
                    id = obj.optString("id", "mod_$i"),
                    tabId = obj.optString("tabId", "tab_0"),
                    type = moduleType,
                    title = obj.optString("title", "Module"),
                    subtitle = obj.optString("subtitle", ""),
                    iconKey = obj.optString("iconKey", "spark"),
                    isVisible = obj.optBoolean("isVisible", true),
                    counterValue = obj.optInt("counterValue", 0),
                    counterStep = obj.optInt("counterStep", 1),
                    counterUnit = obj.optString("counterUnit", ""),
                    timerTotalSeconds = obj.optInt("timerTotalSeconds", 300),
                    timerRemainingSeconds = obj.optInt("timerRemainingSeconds", 300),
                    noteContent = obj.optString("noteContent", ""),
                    checklistItems = checklist,
                    toggleOptions = toggles,
                    actionKind = obj.optString("actionKind", "IN_SPACE_TRIGGER"),
                    actionData = obj.optString("actionData", ""),
                    calcExpression = obj.optString("calcExpression", ""),
                    calcResult = obj.optString("calcResult", "0"),
                    aiPersona = obj.optString("aiPersona", ""),
                    aiLastReply = obj.optString("aiLastReply", ""),
                    webUrl = obj.optString("webUrl", ""),
                    hideCssSelectors = obj.optString("hideCssSelectors", "")
                )
            }
        }.getOrDefault(emptyList())
    }
}
