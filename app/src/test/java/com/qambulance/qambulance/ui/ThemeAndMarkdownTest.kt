package com.qambulance.qambulance.ui

import com.qambulance.qambulance.ui.components.MarkdownBlock
import com.qambulance.qambulance.ui.components.parseMarkdown
import com.qambulance.qambulance.ui.theme.AppThemeSetting
import com.qambulance.qambulance.ui.theme.resolvePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeAndMarkdownTest {
    @Test
    fun allTenThemeOptionsResolveToPalettes() {
        assertEquals(10, AppThemeSetting.values().size)
        assertEquals(
            9,
            AppThemeSetting
                .values()
                .filterNot { it == AppThemeSetting.SYSTEM }
                .map { theme ->
                    val palette = resolvePalette(theme, isSystemDark = false)
                    palette.background to palette.primary
                }.toSet()
                .size,
        )
        AppThemeSetting.values().forEach { theme ->
            assertNotNull(resolvePalette(theme, isSystemDark = false))
            assertNotNull(resolvePalette(theme, isSystemDark = true))
        }
    }

    @Test
    fun markdownRendersHeadingsParagraphsLineBreaksAndListsAsBlocks() {
        val blocks =
            parseMarkdown(
                """
                # Authors
                Kyam
                and collaborators

                - Map data
                - Icons
                """.trimIndent(),
            )

        assertEquals(MarkdownBlock.Heading(1, "Authors"), blocks[0])
        assertEquals(MarkdownBlock.Paragraph("Kyam\nand collaborators"), blocks[1])
        assertTrue(blocks[2] is MarkdownBlock.ListItems)
        assertEquals(listOf("Map data", "Icons"), (blocks[2] as MarkdownBlock.ListItems).items)
    }
}
