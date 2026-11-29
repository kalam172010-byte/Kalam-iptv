package com.example

import com.example.data.model.ChannelCategory
import com.example.data.parser.M3uParser
import com.example.data.repository.IptvRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun parsesTamilM3uEntriesExtractsMetadataAndCategorizes() {
        val sampleM3u = """
            #EXTM3U
            #EXTINF:-1 tvg-id="PuthiyaThalaimurai.in" tvg-logo="https://example.com/pt.png" group-title="News",Puthiya Thalaimurai (720p)
            https://stream.example.com/pt/index.m3u8
            #EXTINF:-1 tvg-id="SunMusic.in" tvg-logo="https://example.com/sm.png" group-title="Music",Sun Music [Geo-blocked]
            https://stream.example.com/sunmusic/live.m3u8
            #EXTINF:-1 tvg-id="KTV.in" tvg-logo="" group-title="",KTV Movies
            http://stream.example.com/ktv.m3u8
            #EXTINF:-1 tvg-id="VijayTV.in" tvg-logo="https://example.com/vijay.png" group-title="General",Vijay TV
            https://stream.example.com/vijay/master.m3u8
            #EXTINF:-1 tvg-id="Dup.in" group-title="News",Duplicate URL Ignored
            https://stream.example.com/pt/index.m3u8
        """.trimIndent()

        val channels = M3uParser.parse(sampleM3u)

        assertEquals(4, channels.size)

        val ktv = channels.first { it.name == "KTV Movies" }
        assertEquals(ChannelCategory.MOVIES, ktv.category)
        assertNull(ktv.logoUrl)

        val pt = channels.first { it.name == "Puthiya Thalaimurai" }
        assertEquals(ChannelCategory.NEWS, pt.category)
        assertEquals("https://example.com/pt.png", pt.logoUrl)

        val sunMusic = channels.first { it.name == "Sun Music" }
        assertEquals(ChannelCategory.MUSIC, sunMusic.category)

        val vijay = channels.first { it.name == "Vijay TV" }
        assertEquals(ChannelCategory.ENTERTAINMENT, vijay.category)
    }

    @Test
    fun createsDirectStreamChannelFromSingleLiveUrl() {
        val customNamed = M3uParser.createDirectStreamChannel(
            url = "https://live.example.com/tamil/polimer_news.m3u8",
            customTitle = "Polimer News Live"
        )
        assertEquals("Polimer News Live", customNamed.name)
        assertEquals(ChannelCategory.NEWS, customNamed.category)

        val autoInferred = M3uParser.createDirectStreamChannel(
            url = "https://cdn.example.com/streams/sun_music.m3u8"
        )
        assertEquals("Sun Music", autoInferred.name)
        assertEquals(ChannelCategory.MUSIC, autoInferred.category)
    }

    @Test
    fun parsesUtf8BomAndExtVlcOptHeaders() {
        val sampleWithBom = "\uFEFF#EXTM3U\n" +
            "#EXTINF:-1 tvg-id=\"Polimer.in\" group-title=\"News\",Polimer News\n" +
            "#EXTVLCOPT:http-user-agent=CustomPlayer/2.0\n" +
            "#EXTVLCOPT:http-referrer=https://polimer.example.com/\n" +
            "https://stream.example.com/polimer/index.m3u8\n"

        val channels = M3uParser.parse(sampleWithBom)
        assertEquals(1, channels.size)
        assertEquals("Polimer News", channels.first().name)
        assertEquals("CustomPlayer/2.0", channels.first().userAgent)
        assertEquals("https://polimer.example.com/", channels.first().referrer)
    }

    @Test
    fun audioXMpegUrlPlaylistIsNeverTreatedAsBinaryAudioStream() {
        assertFalse(
            IptvRepository.isBinaryMediaStream(
                contentType = "audio/x-mpegurl",
                url = "https://iptv-org.github.io/iptv/languages/tam.m3u"
            )
        )
        assertFalse(
            IptvRepository.isBinaryMediaStream(
                contentType = "application/vnd.apple.mpegurl",
                url = "https://example.com/playlist"
            )
        )
        assertTrue(
            IptvRepository.isBinaryMediaStream(
                contentType = "video/mp4",
                url = "https://cdn.example.com/live/channel"
            )
        )
        assertTrue(
            IptvRepository.isBinaryMediaStream(
                contentType = "audio/mpeg",
                url = "https://radio.example.com/tamilfm"
            )
        )
    }
}
