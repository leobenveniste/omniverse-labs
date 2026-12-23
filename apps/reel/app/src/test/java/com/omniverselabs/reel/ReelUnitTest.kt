package com.omniverselabs.reel

import com.omniverselabs.reel.data.trakt.MediaType
import com.omniverselabs.reel.data.trakt.PkceHelper
import com.omniverselabs.reel.data.trakt.TraktJsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReelUnitTest {

    @Test
    fun pkceHelperGeneratesValidS256ChallengeAndState() {
        val pair = PkceHelper.generate()
        assertTrue(pair.codeVerifier.length in 43..128)
        assertTrue(pair.state.length >= 24)
        assertEquals(pair.codeChallenge, PkceHelper.challengeFromVerifier(pair.codeVerifier))
        assertTrue(!pair.codeChallenge.contains("="))
        assertTrue(!pair.codeChallenge.contains("+"))
        assertTrue(!pair.codeChallenge.contains("/"))
    }

    @Test
    fun normalizeImageUrlPrependsHttps() {
        assertEquals(
            "https://walter-r2.trakt.tv/images/movies/000/012/601/posters/thumb/abc.jpg.webp",
            TraktJsonParser.normalizeImageUrl("walter-r2.trakt.tv/images/movies/000/012/601/posters/thumb/abc.jpg.webp")
        )
        assertEquals(
            "https://example.com/a.webp",
            TraktJsonParser.normalizeImageUrl("http://example.com/a.webp")
        )
        assertEquals(
            "https://example.com/b.webp",
            TraktJsonParser.normalizeImageUrl("//example.com/b.webp")
        )
        assertNull(TraktJsonParser.normalizeImageUrl("   "))
    }

    @Test
    fun parseTrendingListExtractsMetadataAndWebpImages() {
        val json = """
            [
              {
                "watchers": 42,
                "movie": {
                  "title": "TRON: Legacy",
                  "year": 2010,
                  "rating": 7.45,
                  "runtime": 125,
                  "ids": { "trakt": 12601, "slug": "tron-legacy-2010", "tmdb": 20526 },
                  "images": {
                    "poster": ["walter-r2.trakt.tv/images/movies/000/012/601/posters/thumb/p.jpg.webp"],
                    "fanart": ["walter-r2.trakt.tv/images/movies/000/012/601/fanarts/medium/f.jpg.webp"]
                  }
                }
              }
            ]
        """.trimIndent()
        val items = TraktJsonParser.parseTrendingList(json, MediaType.MOVIE)
        assertEquals(1, items.size)
        val item = items.first()
        assertEquals("TRON: Legacy", item.title)
        assertEquals(12601, item.traktId)
        assertEquals(2010, item.year)
        assertEquals("https://walter-r2.trakt.tv/images/movies/000/012/601/posters/thumb/p.jpg.webp", item.images.posterUrl)
        assertEquals("https://walter-r2.trakt.tv/images/movies/000/012/601/fanarts/medium/f.jpg.webp", item.images.fanartUrl)
    }

    @Test
    fun parseShowProgressCalculatesNextEpisodeAndProgress() {
        val showJson = """{ "title": "Severance", "year": 2022, "ids": { "trakt": 159500 } }"""
        val show = TraktJsonParser.parseMedia(org.json.JSONObject(showJson), MediaType.SHOW)
        val progressJson = """
            {
              "aired": 10,
              "completed": 4,
              "last_watched_at": "2026-12-20T21:00:00.000Z",
              "next_episode": {
                "season": 1,
                "number": 5,
                "title": "The Grim Barbarity of Optics and Design",
                "ids": { "trakt": 500001 }
              }
            }
        """.trimIndent()
        val upNext = TraktJsonParser.parseShowProgress(show, progressJson)
        assertNotNull(upNext)
        assertEquals("S01E05", upNext!!.episodeCode)
        assertEquals(0.4f, upNext.progressFraction, 0.001f)
    }

    @Test
    fun streamingAppLauncherMapsKnownProviders() {
        assertEquals(
            "com.netflix.mediaclient",
            com.omniverselabs.reel.data.tmdb.StreamingAppLauncher.packageForProvider("Netflix")
        )
        assertEquals(
            "com.disney.disneyplus",
            com.omniverselabs.reel.data.tmdb.StreamingAppLauncher.packageForProvider("Disney Plus")
        )
        assertTrue(
            com.omniverselabs.reel.data.tmdb.StreamingAppLauncher
                .fallbackSearchUrl("Max", "Dune")
                .startsWith("https://www.google.com/search?q=")
        )
    }

    @Test
    fun finaleBadgeClassificationDetectsSeasonAndSeriesFinale() {
        val returningShow = com.omniverselabs.reel.data.trakt.MediaItem(
            traktId = 1, type = MediaType.SHOW, title = "Severance", status = "returning series"
        )
        val endedShow = com.omniverselabs.reel.data.trakt.MediaItem(
            traktId = 2, type = MediaType.SHOW, title = "Succession", status = "ended"
        )
        val seasonFinale = com.omniverselabs.reel.data.trakt.UpNextItem(
            show = returningShow, nextSeason = 2, nextEpisode = 10, episodeTitle = "Cold Harbor",
            episodeTraktId = 10, completedCount = 9, totalAired = 10
        )
        val seriesFinale = com.omniverselabs.reel.data.trakt.UpNextItem(
            show = endedShow, nextSeason = 4, nextEpisode = 10, episodeTitle = "With Open Eyes",
            episodeTraktId = 20, completedCount = 9, totalAired = 10
        )
        assertEquals("FINALE", seasonFinale.finaleType)
        assertEquals("SERIES FINALE", seriesFinale.finaleType)
    }
}
