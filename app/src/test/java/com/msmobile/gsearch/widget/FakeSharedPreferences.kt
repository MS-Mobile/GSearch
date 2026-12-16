package com.msmobile.gsearch.widget

import android.content.SharedPreferences

/**
 * An in-memory [SharedPreferences], so the store can be tested without a device.
 *
 * Holds only strings and ints, which is all the store writes. Anything else fails loudly
 * rather than pretending to have been saved.
 */
class FakeSharedPreferences : SharedPreferences {

    private val values = mutableMapOf<String, Any>()

    override fun getAll(): Map<String, *> = values.toMap()
    override fun getString(key: String, defValue: String?) = values[key] as String? ?: defValue
    override fun getInt(key: String, defValue: Int) = values[key] as Int? ?: defValue
    override fun contains(key: String) = key in values
    override fun edit(): SharedPreferences.Editor = FakeEditor()

    override fun getStringSet(key: String, defValues: Set<String>?) = unsupported()
    override fun getLong(key: String, defValue: Long) = unsupported()
    override fun getFloat(key: String, defValue: Float) = unsupported()
    override fun getBoolean(key: String, defValue: Boolean) = unsupported()
    override fun registerOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = unsupported()
    override fun unregisterOnSharedPreferenceChangeListener(
        listener: SharedPreferences.OnSharedPreferenceChangeListener,
    ) = unsupported()

    private fun unsupported(): Nothing = throw UnsupportedOperationException()

    /** As on a device, the last operation on a key within one edit is the one that counts. */
    private inner class FakeEditor : SharedPreferences.Editor {
        private val removals = mutableSetOf<String>()
        private val writes = mutableMapOf<String, Any>()

        override fun putString(key: String, value: String?) = put(key, value)
        override fun putInt(key: String, value: Int) = put(key, value)
        override fun remove(key: String) = put(key, null)

        override fun putStringSet(key: String, values: Set<String>?) = unsupported()
        override fun putLong(key: String, value: Long) = unsupported()
        override fun putFloat(key: String, value: Float) = unsupported()
        override fun putBoolean(key: String, value: Boolean) = unsupported()
        override fun clear() = unsupported()

        override fun commit(): Boolean {
            values.keys.removeAll(removals)
            values.putAll(writes)
            return true
        }

        override fun apply() {
            commit()
        }

        private fun put(key: String, value: Any?): SharedPreferences.Editor = apply {
            if (value == null) {
                writes.remove(key)
                removals.add(key)
            } else {
                removals.remove(key)
                writes[key] = value
            }
        }
    }
}
