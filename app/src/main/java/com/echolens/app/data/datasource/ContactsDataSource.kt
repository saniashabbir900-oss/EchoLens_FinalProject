package com.echolens.app.data.datasource

import android.content.Context
import android.provider.ContactsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ContactsDataSource @Inject constructor(
    @ApplicationContext private val context: Context
) {

    fun getAllContactNames(): List<String> = runCatching {
        val names = mutableListOf<String>()
        val cursor = context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
            "${ContactsContract.Contacts.IN_VISIBLE_GROUP} = 1 AND ${ContactsContract.Contacts.HAS_PHONE_NUMBER} = 1",
            null,
            "${ContactsContract.Contacts.DISPLAY_NAME_PRIMARY} ASC"
        )
        cursor?.use {
            val nameIndex = it.getColumnIndex(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY)
            while (it.moveToNext()) {
                val name = it.getString(nameIndex)?.takeIf { n -> n.isNotBlank() }
                if (name != null) names.add(name)
            }
        }
        names
    }.getOrDefault(emptyList())

    fun searchContacts(query: String): List<String> {
        if (query.isBlank()) return emptyList()
        return getAllContactNames().filter { it.contains(query, ignoreCase = true) }
    }
}
