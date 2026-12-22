package com.shyakdas.gully.platform

import com.shyakdas.gully.core.KeyValue
import platform.Foundation.NSUserDefaults

class AppleDisk : KeyValue {
    private val defaults = NSUserDefaults.standardUserDefaults
    override fun read(key: String): String? = defaults.stringForKey(key)
    override fun write(key: String, value: String) = defaults.setObject(value, forKey = key)
}
