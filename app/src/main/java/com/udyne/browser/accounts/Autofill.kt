package com.udyne.browser.accounts

import com.udyne.browser.userscript.UserScripts

/** Mencocokkan akun dengan halaman dan membuat skrip pengisi formulir. Tanpa Android agar bisa diuji. */
object Autofill {
    /** "https://www.Example.com:8080/a?b" menjadi "example.com". */
    fun siteKey(text: String): String = text.trim().lowercase()
        .substringAfter("://")
        .substringBefore('/').substringBefore('?').substringBefore('#')
        .substringAfter('@')
        .substringBefore(':')
        .removePrefix("www.")

    /** Akun untuk situs yang sama atau induknya: akun "example.com" berlaku di "login.example.com". */
    fun matching(accounts: List<Account>, pageUrl: String): List<Account> {
        val host = siteKey(pageUrl)
        if (host.isEmpty()) return emptyList()
        return accounts.filter {
            val site = siteKey(it.site)
            site.isNotEmpty() && (host == site || host.endsWith(".$site"))
        }
    }

    /** Skrip yang mengisi kolom kata sandi dan kolom teks tepat sebelumnya; mengembalikan 1 bila berhasil. */
    fun script(user: String, password: String): String =
        "(function(){var u=" + UserScripts.jsString(user) +
            ",p=" + UserScripts.jsString(password) + ";" + FILL_BODY + "})()"

    private const val FILL_BODY = "var pw=document.querySelector('input[type=password]');" +
        "if(!pw)return 0;" +
        "var all=[].slice.call(document.querySelectorAll('input'));" +
        "var user=null;" +
        "for(var i=all.indexOf(pw)-1;i>=0;i--){" +
        "var t=(all[i].type||'text').toLowerCase();" +
        "if(!all[i].disabled&&['text','email','tel'].indexOf(t)>=0){user=all[i];break;}}" +
        "function put(el,v){" +
        "Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(el,v);" +
        "el.dispatchEvent(new Event('input',{bubbles:true}));" +
        "el.dispatchEvent(new Event('change',{bubbles:true}));}" +
        "if(user)put(user,u);put(pw,p);return 1;"
}
