package com.appventures.donotscroll.util

import java.security.MessageDigest

object Security {
    fun sha256(input: String): String {
        val md = MessageDigest.getInstance("SHA-256")
        val hash = md.digest(input.toByteArray())
        return hash.joinToString("") { "%02x".format(it) }
    }
}