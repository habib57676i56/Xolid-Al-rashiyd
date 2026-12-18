package com.example

import com.example.data.model.MediaType
import com.example.data.model.Scholar
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.ui.components.formatDuration
import com.example.ui.viewmodel.AdminDashboardViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun extractYoutubeId_parses_standard_short_live_and_embed_urls() {
        assertEquals(
            "dQw4w9WgXcQ",
            AdminDashboardViewModel.extractYoutubeId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=12s")
        )
        assertEquals(
            "abc123XYZ_9",
            AdminDashboardViewModel.extractYoutubeId("https://youtu.be/abc123XYZ_9?si=share123")
        )
        assertEquals(
            "xyz98765432",
            AdminDashboardViewModel.extractYoutubeId("https://www.youtube.com/embed/xyz98765432")
        )
        assertEquals(
            "shrt1234567",
            AdminDashboardViewModel.extractYoutubeId("https://youtube.com/shorts/shrt1234567?feature=share")
        )
        assertEquals(
            "live1234567",
            AdminDashboardViewModel.extractYoutubeId("https://www.youtube.com/live/live1234567?si=test")
        )
        assertEquals(
            "rawId_12345",
            AdminDashboardViewModel.extractYoutubeId("rawId_12345")
        )
        assertNull(AdminDashboardViewModel.extractYoutubeId("   "))
    }

    @Test
    fun normalizeDirectVideoUrl_converts_drive_and_dropbox_share_links() {
        assertEquals(
            "https://drive.google.com/uc?export=download&id=1AbCdEfGhIjK",
            com.example.media.MediaMetadataHelper.normalizeDirectVideoUrl(
                "https://drive.google.com/file/d/1AbCdEfGhIjK/view?usp=sharing"
            )
        )
        assertEquals(
            "https://www.dropbox.com/s/test/video.mp4?dl=1",
            com.example.media.MediaMetadataHelper.normalizeDirectVideoUrl(
                "https://www.dropbox.com/s/test/video.mp4?dl=0"
            )
        )
        assertNull(com.example.media.MediaMetadataHelper.normalizeDirectVideoUrl(" "))
    }

    @Test
    fun formatDuration_formats_mmss_and_hhmmss_correctly() {
        assertEquals("00:00", formatDuration(-5))
        assertEquals("01:05", formatDuration(65))
        assertEquals("1:01:05", formatDuration(3665))
    }

    @Test
    fun models_preserve_safe_defaults_and_roles() {
        val scholar = Scholar(fullName = "Sheikh Khalid Al-Rashed", featured = true, priorityRank = 1L)
        assertEquals("published", scholar.visibility)
        assertTrue(scholar.featured)

        val profile = UserProfile(role = "ADMIN")
        assertEquals(UserRole.ADMIN, profile.parsedRole)

        val unknownProfile = UserProfile(role = "INVALID_ROLE")
        assertEquals(UserRole.USER, unknownProfile.parsedRole)
        assertEquals(MediaType.YOUTUBE.name, MediaType.YOUTUBE.name)
    }
}
