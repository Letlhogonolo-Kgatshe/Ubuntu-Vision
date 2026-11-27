package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** res/xml/network_security_config.xml and InputChecks.plainHttpAllowed must agree, and cleartext stays off. */
class NetworkSecurityConfigTest {
    private val xml = listOf("src/main/res/xml/network_security_config.xml", "app/src/main/res/xml/network_security_config.xml")
        .map(::File).first { it.exists() }
    private val doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(xml)

    @Test fun cleartextIsOffByDefault() {
        val base = doc.getElementsByTagName("base-config").item(0) as Element
        assertEquals("false", base.getAttribute("cleartextTrafficPermitted"))
    }

    @Test fun plainHttpListMatchesTheApp() {
        val domains = doc.getElementsByTagName("domain")
        val exact = mutableSetOf<String>()
        val suffixes = mutableSetOf<String>()
        for (i in 0 until domains.length) {
            val d = domains.item(i) as Element
            val parent = d.parentNode as Element
            assertEquals("true", parent.getAttribute("cleartextTrafficPermitted"))
            if (d.getAttribute("includeSubdomains") == "true") suffixes += d.textContent.trim() else exact += d.textContent.trim()
        }
        assertEquals(InputChecks.PLAIN_HTTP_EXACT, exact)
        assertEquals(InputChecks.PLAIN_HTTP_SUFFIXES, suffixes)
    }

    @Test fun onlyLocalNamesMayUsePlainHttp() {
        listOf("localhost", "127.0.0.1", "my-pc.local", "MY-PC.LOCAL.", "nas.home.arpa", "router.lan").forEach {
            assertTrue(it, InputChecks.plainHttpAllowed(it))
        }
        listOf("api.openai.com", "192.168.1.20", "local.example.com", "evil.local.example.com", "notlocal", "", null).forEach {
            assertFalse("$it", InputChecks.plainHttpAllowed(it))
        }
    }
}
