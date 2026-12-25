package com.example.cafepos

import com.example.cafepos.data.remote.FakeApiServiceImpl
import com.example.cafepos.domain.model.SelectedModifier
import com.example.cafepos.domain.model.Selection
import com.example.cafepos.domain.validation.validate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogValidatorTest {

    private val catalog = FakeApiServiceImpl.buildAppendixACatalog()
    private val productsMap = catalog.allProduct.associateBy { it.id }

    @Test
    fun testTC01_LatteWithNoSize() {
        val latte = productsMap["latte"]!!
        val selection = Selection(
            productId = latte.id,
            sizeId = null,
            modifierSelections = emptyList(),
            quantity = 1
        )

        val errors = validate(selection, latte, catalog)
        assertTrue(errors.any { it.ruleId == "SIZE_REQUIRED" })
    }

    @Test
    fun testTC02_AmericanoRegularExtraShotX3() {
        val americano = productsMap["americano"]!!
        val selection = Selection(
            productId = americano.id,
            sizeId = "regular",
            modifierSelections = listOf(SelectedModifier("extra_shot", 3)),
            quantity = 1
        )

        val errors = validate(selection, americano, catalog)
        assertTrue(errors.any { it.ruleId == "shots" })
    }

    @Test
    fun testTC03_LatteRegularHazelnutNoMilk() {
        val latte = productsMap["latte"]!!
        val selection = Selection(
            productId = latte.id,
            sizeId = "regular",
            modifierSelections = listOf(SelectedModifier("hazelnut", 1)),
            quantity = 1
        )

        val errors = validate(selection, latte, catalog)
        assertTrue(errors.any { it.ruleId == "R1" })
    }

    @Test
    fun testTC04_LatteLargeAlmondCaramelHazelnutVanilla() {
        val latte = productsMap["latte"]!!
        val selection = Selection(
            productId = latte.id,
            sizeId = "large",
            modifierSelections = listOf(
                SelectedModifier("almond", 1),
                SelectedModifier("caramel", 1),
                SelectedModifier("hazelnut", 1),
                SelectedModifier("vanilla", 1)
            ),
            quantity = 1
        )

        val errors = validate(selection, latte, catalog)

        // R2 violation: Almond excludes Caramel
        assertTrue(errors.any { it.ruleId == "R2" })
        // Syrup maxDistinct 2 violation (Caramel, Hazelnut, Vanilla = 3 distinct)
        assertTrue(errors.any { it.ruleId == "syrup" })
    }
}
