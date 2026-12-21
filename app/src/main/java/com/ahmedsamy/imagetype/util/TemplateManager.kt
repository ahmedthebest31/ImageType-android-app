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

class TemplateSerializer {
    private val templateListType = Types.newParameterizedType(List::class.java, Template::class.java)
    private val templatesAdapter = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
        .adapter<List<Template>>(templateListType)

    fun fromJson(json: String): List<Template> {
        return templatesAdapter.fromJson(json) ?: emptyList()
    }

    fun toJson(templates: List<Template>): String {
        return templatesAdapter.toJson(templates)
    }
}
