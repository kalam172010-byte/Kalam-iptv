package com.example

import com.example.data.model.ChannelCategory
import com.example.data.parser.M3uParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
