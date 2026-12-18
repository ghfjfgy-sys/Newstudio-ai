package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.ai.MimicBlueprintFactory
import com.example.data.MimicJsonCodec
import com.example.data.local.MimicDatabase
import com.example.data.local.MimicRepository
import com.example.model.InstalledAppInfo
import com.example.model.ModuleType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MimicSpaceRobolectricTest {

    private lateinit var db: MimicDatabase
    private lateinit var repository: MimicRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, MimicDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = MimicRepository(db.mimicAppDao())
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `blank space creation and Room persistence round trip succeeds`() = runBlocking {
        val aim = InstalledAppInfo(
            packageName = "com.example.calculator",
            label = "Calculator",
            isSystemApp = true,
            categoryLabel = "Utility"
        )
        val created = MimicBlueprintFactory.createBlankSpace(
            app = aim,
            customName = "Cosmic Calc",
            accentColorKey = "cyan"
        )
        val extraCounter = MimicBlueprintFactory.createNewModule(
            tabId = created.tabs.first().id,
            type = ModuleType.COUNTER,
            title = "Calculations Run",
            subtitle = ""
        )
        val withExtra = created.copy(modules = created.modules + extraCounter)

        repository.save(withExtra)

        val fetched = repository.getById(created.id)
        assertNotNull(fetched)
        assertEquals("Cosmic Calc", fetched?.customName)
        assertEquals(withExtra.modules.size, fetched?.modules?.size)

        val all = repository.allMimicApps.first()
        assertEquals(1, all.size)

        repository.delete(created.id)
        assertNull(repository.getById(created.id))
    }

    @Test
    fun `json codec encodes and decodes modules with checklist and toggles`() {
        val checklist = MimicBlueprintFactory.createNewModule("tab_0", ModuleType.CHECKLIST, "Tasks", "")
        val toggles = MimicBlueprintFactory.createNewModule("tab_0", ModuleType.TOGGLE_GROUP, "Modes", "")
        val encoded = MimicJsonCodec.encodeModules(listOf(checklist, toggles))
        val decoded = MimicJsonCodec.decodeModules(encoded)

        assertEquals(2, decoded.size)
        assertEquals(ModuleType.CHECKLIST, decoded[0].type)
        assertEquals(1, decoded[0].checklistItems.size)
        assertEquals(ModuleType.TOGGLE_GROUP, decoded[1].type)
        assertEquals(2, decoded[1].toggleOptions.size)
    }

    @Test
    fun `game space creation configures game tabs badge and persists isGame`() = runBlocking {
        val game = InstalledAppInfo(
            packageName = "com.example.spaceracer",
            label = "Space Racer",
            isSystemApp = false,
            isGame = true,
            categoryLabel = "Games",
            launchActivityName = "com.example.spaceracer.GameActivity"
        )
        val gameSpace = MimicBlueprintFactory.createBlankSpace(
            app = game,
            customName = "Space Racer Mod",
            accentColorKey = "amber"
        )
        repository.save(gameSpace)

        val loaded = repository.getById(gameSpace.id)
        assertNotNull(loaded)
        assertEquals(true, loaded?.isGame)
        assertEquals(false, loaded?.showLaunchOriginalButton)
        assertEquals("GAME", loaded?.outerBadgeText)
        assertEquals("Play", loaded?.tabs?.firstOrNull()?.label)
    }

    @Test
    fun `web frame module preserves url and css hide selectors in json`() {
        val webMod = MimicBlueprintFactory.createNewModule(
            tabId = "tab_0",
            type = ModuleType.WEB_FRAME,
            title = "YouTube Space",
            subtitle = "",
            extraInput = "m.youtube.com"
        ).copy(hideCssSelectors = "header, .ads")

        val encoded = MimicJsonCodec.encodeModules(listOf(webMod))
        val decoded = MimicJsonCodec.decodeModules(encoded)

        assertEquals(1, decoded.size)
        assertEquals(ModuleType.WEB_FRAME, decoded[0].type)
        assertEquals("https://m.youtube.com", decoded[0].webUrl)
        assertEquals("header, .ads", decoded[0].hideCssSelectors)
    }

    @Test
    fun `known web app url resolves YouTube by package or label and sanitizes zap selectors`() {
        assertEquals(
            "https://m.youtube.com",
            com.example.data.KnownWebAppUrls.resolve("com.google.android.youtube", "YouTube")
        )
        assertEquals(
            "https://m.youtube.com",
            com.example.data.KnownWebAppUrls.resolve("com.custom.pkg", "YouTube ReVanced")
        )
        assertEquals(
            "ytm-pivot-bar-renderer > button:nth-of-type(2)",
            com.example.ui.components.sanitizeCssSelector("ytm-pivot-bar-renderer > button:nth-of-type(2)")
        )
        assertEquals("", com.example.ui.components.sanitizeCssSelector("body"))
        assertEquals("div.ad", com.example.ui.components.sanitizeCssSelector("div.ad{display:block}"))
    }
}
