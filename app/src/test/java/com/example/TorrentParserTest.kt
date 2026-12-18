package com.example

import com.example.data.model.SourceKind
import com.example.domain.TorrentParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TorrentParserTest {

    @Test
    fun parseMagnet_extractsHashNameTrackersAndMetadata() {
        val magnet = "magnet:?xt=urn:btih:08ADA5A7A6183AAE1E09D831DF6748D566095A10" +
            "&dn=Sintel.2010.2160p.HDR.WEB-DL.HEVC.Atmos.Dual.ENG" +
            "&tr=udp%3A%2F%2Ftracker.opentrackr.org%3A1337%2Fannounce"

        val parsed = TorrentParser.parseTextInput(magnet)

        assertTrue(parsed.isValid)
        assertEquals(SourceKind.MAGNET, parsed.kind)
        assertEquals("08ada5a7a6183aae1e09d831df6748d566095a10", parsed.infoHash)
        assertEquals("Sintel", parsed.metadata.cleanTitle)
        assertEquals("4K", parsed.metadata.resolution)
        assertEquals("HDR", parsed.metadata.hdr)
        assertEquals("HEVC", parsed.metadata.codec)
        assertEquals("Atmos", parsed.metadata.audio)
        assertEquals(1, parsed.trackers.size)
        assertTrue(parsed.metadata.languages.contains("Dual"))
        assertTrue(parsed.metadata.languages.contains("ENG"))
    }

    @Test
    fun parsePlainHexHash_buildsCanonicalMagnet() {
        val hash = "dd8255ecdc7ca55fb0bbf81323d87062db1f6d1c"
        val parsed = TorrentParser.parseTextInput(hash)

        assertTrue(parsed.isValid)
        assertEquals(SourceKind.INFO_HASH, parsed.kind)
        assertEquals(hash, parsed.infoHash)
        assertTrue(parsed.canonicalMagnet.startsWith("magnet:?xt=urn:btih:$hash"))
    }

    @Test
    fun parseBase32Magnet_convertsToHexInfoHash() {
        val magnet = "magnet:?xt=urn:btih:BCW2LJ5GDA5K4HQJ3AY56Z2I2VTASWQQ&dn=Test.1080p"
        val parsed = TorrentParser.parseTextInput(magnet)

        assertTrue(parsed.isValid)
        assertEquals(40, parsed.infoHash.length)
        assertEquals("08ada5a7a6183aae1e09d831df6748d566095a10", parsed.infoHash)
    }

    @Test
    fun parseDirectHttpsUrl_identifiesDirectStream() {
        val url = "https://example.org/videos/Demo.1080p.mp4"
        val parsed = TorrentParser.parseTextInput(url)

        assertTrue(parsed.isValid)
        assertEquals(SourceKind.DIRECT_URL, parsed.kind)
        assertEquals(url, parsed.directHttpUrl)
        assertEquals("1080p", parsed.metadata.resolution)
    }

    @Test
    fun parseInvalidInput_returnsInvalid() {
        val parsed = TorrentParser.parseTextInput("esto no es un magnet ni hash")
        assertFalse(parsed.isValid)
    }

    @Test
    fun parseBencodeTorrentBytes_computesInfoHashAndFiles() {
        // Minimal valid single-file bencoded torrent:
        // d8:announce22:http://tracker/ann4:infod6:lengthi1048576e4:name12:sample.1080p12:piece lengthi16384e6:pieces20:01234567890123456789ee
        val infoDict = "d6:lengthi1048576e4:name16:sample.1080p.mkv12:piece lengthi16384e6:pieces20:01234567890123456789e"
        val announce = "http://tracker.local/announce"
        val torrent = "d8:announce${announce.length}:$announce" + "4:info${infoDict}e"
        val bytes = torrent.toByteArray(Charsets.ISO_8859_1)

        val parsed = TorrentParser.parseTorrentBytes(bytes, "sample.torrent")

        assertTrue(parsed.isValid)
        assertEquals(SourceKind.TORRENT_FILE, parsed.kind)
        assertEquals(40, parsed.infoHash.length)
        assertEquals("sample.1080p.mkv", parsed.displayName)
        assertEquals(1048576L, parsed.totalSizeBytes)
        assertEquals(1, parsed.files.size)
        assertTrue(parsed.files.first().isVideo)
        assertEquals(listOf(announce), parsed.trackers)
    }
}
