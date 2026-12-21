package com.ahmedsamy.imagetype.util

import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class Template(
    val id: String,
    val name: String,
    val text: String,
    val fitText: Boolean,
    val fontSize: Float,
    val textPosition: String,
    val fontFamily: String,
    val fontStyle: String,
    val textColor: String,
    val textShadow: Boolean,
    // The two effects used to be one flag. Null means the template predates the split, and
    // it is then read as the shadow's value, which is what that one flag drew.
    val textOutline: Boolean? = null,
    val dimensions: String,
    val bgType: String,
    val bgColor: String,
    val imageQuality: String,
    // The picture the template was drawn on, as the name it was copied to inside the app's
    // own storage. Null on a template that never had one, and on templates saved before
    // templates kept their picture; defaulted so the JSON those versions wrote still reads.
    val bgImage: String? = null
)

/**
 * What came back from the stored template list.
 *
 * [unreadable] counts the entries that could not be parsed and were skipped. [failed] means
 * the stored value could not be read at all, and nothing may be written over it.
 */
data class TemplateReadResult(
    val templates: List<Template>,
    val unreadable: Int = 0,
    val failed: Boolean = false
)

/**
 * Reads the stored templates one entry at a time.
 *
 * The list used to be parsed in a single call, so the first malformed entry threw and took
 * every other template with it: the editor showed an empty list, and the next save wrote
 * that empty list over the stored JSON. Each entry is parsed on its own now, and the ones
 * that read are kept.
 */
class TemplateSerializer {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val listType = Types.newParameterizedType(List::class.java, Template::class.java)
    private val rawListType = Types.newParameterizedType(List::class.java, Any::class.java)
    private val templatesAdapter = moshi.adapter<List<Template>>(listType)
    private val rawListAdapter = moshi.adapter<List<Any?>>(rawListType)
    private val entryAdapter = moshi.adapter(Any::class.java)
    private val templateAdapter = moshi.adapter(Template::class.java)

    fun read(json: String): TemplateReadResult {
        val trimmed = json.trim()
        if (trimmed.isEmpty() || trimmed == "null") return TemplateReadResult(emptyList())

        val raw = try {
            rawListAdapter.fromJson(trimmed)
        } catch (e: Exception) {
            null
        } ?: return TemplateReadResult(emptyList(), failed = true)

        val kept = ArrayList<Template>(raw.size)
        var unreadable = 0
        for (entry in raw) {
            val template = try {
                entryAdapter.toJson(entry).let { templateAdapter.fromJson(it) }
            } catch (e: Exception) {
                null
            }
            if (template != null) kept += template else unreadable++
        }
        return TemplateReadResult(kept, unreadable)
    }

    fun fromJson(json: String): List<Template> = read(json).templates

    fun toJson(templates: List<Template>): String = templatesAdapter.toJson(templates)
}
