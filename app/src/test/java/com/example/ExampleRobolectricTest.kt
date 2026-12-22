package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.RecipeRepository
import com.example.model.RecipeCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Cibus Edulia", appName)
  }

  @Test
  fun `verify recipe repository initial data`() {
    val repo = RecipeRepository()
    val recipes = repo.recipes.value
    assertTrue("Should have initial recipes", recipes.isNotEmpty())
    assertNotNull("Grissini Stirati should be present", recipes.find { it.title.contains("Grissini", ignoreCase = true) })
    assertNotNull("Pane Rustico should be present", recipes.find { it.title.contains("Pane", ignoreCase = true) })
    assertNotNull("Giardiniera in Agrodolce should be present", recipes.find { it.title.contains("giardiniera", ignoreCase = true) })
  }

  @Test
  fun `verify toggle favorite`() {
    val repo = RecipeRepository()
    val firstRecipe = repo.recipes.value.first()
    val initialFav = firstRecipe.isFavorite
    repo.toggleFavorite(firstRecipe.id)
    val updated = repo.getRecipeById(firstRecipe.id)
    assertEquals(!initialFav, updated?.isFavorite)
  }

  @Test
  fun `verify stock repository adjustment and low stock`() {
    val stockRepo = com.example.data.StockRepository()
    val initialItems = stockRepo.stockItems.value
    assertTrue("Should have initial stock", initialItems.isNotEmpty())
    val firstItem = initialItems.first()
    val initialQty = firstItem.quantity

    stockRepo.adjustQuantity(firstItem.id, 5.0)
    val updatedItem = stockRepo.stockItems.value.find { it.id == firstItem.id }
    assertNotNull(updatedItem)
    assertEquals(initialQty + 5.0, updatedItem!!.quantity, 0.001)

    // Adjust downwards to 0
    stockRepo.adjustQuantity(firstItem.id, -1000.0)
    val depletedItem = stockRepo.stockItems.value.find { it.id == firstItem.id }
    assertEquals(0.0, depletedItem!!.quantity, 0.001)
    assertTrue("Should be low stock when quantity is 0", depletedItem.isLowStock)
  }

  @Test
  fun `verify task repository add toggle and delete`() {
    val taskRepo = com.example.data.TaskRepository()
    val initialCount = taskRepo.tasks.value.size
    val newTask = com.example.model.KitchenTask(
      id = "test-task-1",
      title = "Test Prep Task",
      portions = 4,
      dayOfWeek = com.example.model.KitchenDayOfWeek.LUN,
      shift = com.example.model.KitchenShift.PRANZO,
      station = com.example.model.KitchenStation.PRIMI,
      priority = com.example.model.TaskPriority.ALTA
    )
    taskRepo.addTask(newTask)
    assertEquals(initialCount + 1, taskRepo.tasks.value.size)

    taskRepo.toggleTaskCompletion("test-task-1")
    val toggled = taskRepo.tasks.value.find { it.id == "test-task-1" }
    assertNotNull(toggled)
    assertTrue(toggled!!.isCompleted)

    taskRepo.deleteTask("test-task-1")
    assertEquals(initialCount, taskRepo.tasks.value.size)
  }

  @Test
  fun `verify ocr mixed case normalization and translation`() {
    val rawOcr = """
      TORTA DI MELE
      INGREDIENTI
      2SO g di fArIna 00
      I00 g di zUcchero
      3 uOva
      PROCEDIMENTO
      1. Mesco-
      lare tUTte le polveri in una ciotola.
      2. Infornare per 35 minuti.
    """.trimIndent()

    val cleaned = com.example.ai.RecipeAIEngine.normalizeOcrNoiseAndCase(rawOcr)
    assertTrue("Should fix mixed case tUTte -> tutte", cleaned.contains("tutte"))
    assertTrue("Should fix mixed case fArIna -> farina", cleaned.contains("farina"))
    assertTrue("Should fix 2SO g -> 250 g", cleaned.contains("250 g"))
    assertTrue("Should fix I00 g -> 100 g", cleaned.contains("100 g"))
    assertTrue("Should rejoin hyphenated line break Mesco-\\nlare", cleaned.contains("Mescolare"))

    val structured = com.example.ai.RecipeAIEngine.enhanceRecipeOffline(cleaned)
    assertEquals(3, structured.ingredients.size)
    assertEquals(250.0, structured.ingredients[0].amount, 0.01)

    val englishRecipe = "2 cups flour\n100 g sugar\nMix well and bake for 20 mins"
    val metric = com.example.ai.RecipeAIEngine.convertForeignUnitsToMetric(englishRecipe, "IT")
    val translated = com.example.ai.RecipeAIEngine.translateCulinaryTextOffline(metric, "IT")
    assertTrue("Should convert 2 cups to 400 g", translated.contains("400 g"))
    assertTrue("Should translate flour to farina", translated.lowercase().contains("farina"))

    // Verify interactive on-photo word/line box selection filtering
    val boxes = listOf(
      com.example.ai.RecipeAIEngine.OcrDetectedBox(0, "Risotto allo Zafferano", 0.1f, 0.1f, 0.8f, 0.18f, isSelected = true),
      com.example.ai.RecipeAIEngine.OcrDetectedBox(1, "Pubblicità estranea pagina", 0.1f, 0.2f, 0.8f, 0.25f, isSelected = false),
      com.example.ai.RecipeAIEngine.OcrDetectedBox(2, "320 g riso Carnaroli", 0.1f, 0.3f, 0.8f, 0.38f, isSelected = true)
    )
    val reconstructedFromSelected = com.example.ai.RecipeAIEngine.reconstructTextFromOcrBoxes(boxes)
    assertTrue(reconstructedFromSelected.contains("Risotto"))
    assertTrue(reconstructedFromSelected.contains("320 g"))
    assertTrue(!reconstructedFromSelected.contains("Pubblicità"))
  }

  @Test
  fun `verify full custom color parameters without preset themes`() {
    val defaultSettings = com.example.model.KitchenSettings()
    assertTrue(!defaultSettings.hasCustomColors)

    val customSettings = defaultSettings.copy(
      customBgHex = 0xFF101820L,
      customCardHex = 0xFF1A2430L,
      customSurfaceHex = 0xFF223040L,
      customBorderHex = 0xFF2E4055L,
      customPrimaryHex = 0xFF38BDF8L,
      customTextPrimaryHex = 0xFFFFFFFFL,
      customTextSecondaryHex = 0xFFCBD5E1L
    )
    assertTrue(customSettings.hasCustomColors)

    com.example.ui.theme.DynamicKitchenColors.customBgHex = customSettings.customBgHex
    com.example.ui.theme.DynamicKitchenColors.customPrimaryHex = customSettings.customPrimaryHex
    assertEquals(androidx.compose.ui.graphics.Color(0xFF101820L), com.example.ui.theme.RicetteDarkBg)
    assertEquals(androidx.compose.ui.graphics.Color(0xFF38BDF8L), com.example.ui.theme.RicetteGreenPrimary)
  }

  @Test
  fun `verify offline handwriting AI reconstruction and adaptive ink enhancement`() {
    val handwrittenRaw = """
      Carbonara della Nonna
      32o gr spaghetti
      15o gr guanciale
      4 tuonli d'uovo
      8o gr peconino
      q.8. pepe nero
      1. Rosolane il guanciale e mescolane con i tuonli e il peconino.
    """.trimIndent()

    val normalized = com.example.ai.RecipeAIEngine.normalizeOcrNoiseAndCase(handwrittenRaw)
    assertTrue("Should fix 32o gr to 320 g", normalized.contains("320 g"))
    assertTrue("Should fix 15o gr to 150 g", normalized.contains("150 g"))
    assertTrue("Should fix cursive tuonli to tuorli", normalized.lowercase().contains("tuorli"))
    assertTrue("Should fix cursive peconino to pecorino", normalized.lowercase().contains("pecorino"))
    assertTrue("Should fix q.8. to q.b.", normalized.lowercase().contains("q.b."))
    assertTrue("Should fix rosolane to rosolare", normalized.lowercase().contains("rosolare"))

    val structured = com.example.ai.RecipeAIEngine.enhanceRecipeOffline(normalized)
    assertTrue(structured.ingredients.size >= 4)
    assertEquals(320.0, structured.ingredients[0].amount, 0.01)

    // Test adaptive ink enhancement bitmap filter
    val testBmp = android.graphics.Bitmap.createBitmap(48, 48, android.graphics.Bitmap.Config.ARGB_8888)
    testBmp.eraseColor(android.graphics.Color.rgb(225, 220, 210))
    val enhancedBmp = com.example.ai.RecipeAIEngine.enhanceHandwritingBitmapForOcr(testBmp)
    assertEquals(48, enhancedBmp.width)
    assertEquals(48, enhancedBmp.height)

    // Test free-form & tight zoomed cropBitmap normalization
    val sourceBmp = android.graphics.Bitmap.createBitmap(200, 100, android.graphics.Bitmap.Config.ARGB_8888)
    val freeCropped = com.example.ai.RecipeAIEngine.cropBitmap(
      source = sourceBmp,
      leftRatio = 0.20f,
      topRatio = 0.10f,
      rightRatio = 0.70f,
      bottomRatio = 0.85f
    )
    assertEquals(100, freeCropped.width)
    assertEquals(75, freeCropped.height)
  }
}
