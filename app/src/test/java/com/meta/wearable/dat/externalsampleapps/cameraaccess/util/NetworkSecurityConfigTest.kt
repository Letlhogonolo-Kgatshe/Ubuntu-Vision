package com.meta.wearable.dat.externalsampleapps.cameraaccess.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/**
 * res/xml/network_security_config.xml and InputChecks.plainHttpAllowed must agree, cleartext stays off, only the
 * phone's system certificate authorities are trusted, and there are no certificate pins (docs/SECURITY.md,
 * "Certificate pinning: decided against").
 */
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

    @Test fun onlySystemCertificateAuthoritiesAreTrusted() {
        val base = doc.getElementsByTagName("base-config").item(0) as Element
        val anchors = base.getElementsByTagName("certificates")
        assertEquals(1, anchors.length)
        assertEquals("system", (anchors.item(0) as Element).getAttribute("src"))
        // Nowhere else may add user-installed or bundled CAs (a domain-config or debug-overrides with its own anchors).
        assertEquals(1, doc.getElementsByTagName("trust-anchors").length)
        assertEquals(0, doc.getElementsByTagName("debug-overrides").length)
    }

    @Test fun noCertificatePins() {
        // Pinning was weighed and decided against (provider CAs rotate; a stale pin would cut every user off).
        // If pins are ever added, follow docs/SECURITY.md: a backup pin from another CA and an expiration date.
        assertEquals(0, doc.getElementsByTagName("pin-set").length)
    }
}
