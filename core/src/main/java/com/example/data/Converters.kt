package com.example.data

import androidx.room.TypeConverter
import com.example.data.model.JobPart
import com.example.data.model.QuoteItem
import com.example.data.model.InvoiceItem
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

class Converters {
    private val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()

    @TypeConverter
    fun fromStringList(value: String?): List<String>? {
        if (value.isNullOrEmpty()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, String::class.java)
        return moshi.adapter<List<String>>(type).fromJson(value) ?: emptyList()
    }

    @TypeConverter
    fun toStringList(list: List<String>?): String? {
        if (list == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, String::class.java)
        return moshi.adapter<List<String>>(type).toJson(list)
    }

    @TypeConverter
    fun fromJobPartsList(value: String?): List<JobPart>? {
        if (value.isNullOrEmpty()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, JobPart::class.java)
        return moshi.adapter<List<JobPart>>(type).fromJson(value) ?: emptyList()
    }

    @TypeConverter
    fun toJobPartsList(list: List<JobPart>?): String? {
        if (list == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, JobPart::class.java)
        return moshi.adapter<List<JobPart>>(type).toJson(list)
    }

    @TypeConverter
    fun fromQuoteItemList(value: String?): List<QuoteItem>? {
        if (value.isNullOrEmpty()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, QuoteItem::class.java)
        return moshi.adapter<List<QuoteItem>>(type).fromJson(value) ?: emptyList()
    }

    @TypeConverter
    fun toQuoteItemList(list: List<QuoteItem>?): String? {
        if (list == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, QuoteItem::class.java)
        return moshi.adapter<List<QuoteItem>>(type).toJson(list)
    }

    @TypeConverter
    fun fromInvoiceItemList(value: String?): List<InvoiceItem>? {
        if (value.isNullOrEmpty()) return emptyList()
        val type = Types.newParameterizedType(List::class.java, InvoiceItem::class.java)
        return moshi.adapter<List<InvoiceItem>>(type).fromJson(value) ?: emptyList()
    }

    @TypeConverter
    fun toInvoiceItemList(list: List<InvoiceItem>?): String? {
        if (list == null) return "[]"
        val type = Types.newParameterizedType(List::class.java, InvoiceItem::class.java)
        return moshi.adapter<List<InvoiceItem>>(type).toJson(list)
    }
}
