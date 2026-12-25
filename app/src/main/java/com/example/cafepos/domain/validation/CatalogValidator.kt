package com.example.cafepos.domain.validation

import com.example.cafepos.domain.model.Catalog
import com.example.cafepos.domain.model.Product
import com.example.cafepos.domain.model.Selection

fun validate(
    selection: Selection,
    product: Product,
    catalog: Catalog
): List<ValidationError> {
    val errors = mutableListOf<ValidationError>()

    // 1. Size rule: products that have sizes need exactly one
    if (product.sizeList.isNotEmpty()) {
        if (selection.sizeId.isNullOrEmpty() || product.sizeList.none { it.id == selection.sizeId }) {
            errors.add(ValidationError(ruleId = "SIZE_REQUIRED", message = "A size is required"))
        }
    }

    // Selected options map: optionId -> quantity (where quantity > 0)
    val selectedOptionsMap = selection.modifierSelections
        .filter { it.quantity > 0 }
        .associate { it.id to it.quantity }

    // Find option details from catalog/modifierGroup
    val allOptionsMap = catalog.modifierGroup.flatMap { it.options }.associateBy { it.id }

    // 2. Group limits and applicability
    val applicableGroups = product.modifierGroupList

    for (group in applicableGroups) {
        val groupOptions = group.options
        val selectedInGroup = groupOptions.filter { selectedOptionsMap.containsKey(it.id) }
        val totalUnitsInGroup = selectedInGroup.sumOf { selectedOptionsMap[it.id] ?: 0 }
        val distinctCountInGroup = selectedInGroup.size

        // Group max (total units)
        if (group.max > 0 && totalUnitsInGroup > group.max) {
            errors.add(
                ValidationError(
                    ruleId = group.id,
                    message = "${group.name} exceeds maximum total units of ${group.max}"
                )
            )
        }

        // Group maxDistinct (different options)
        if (group.maxDistinct > 0 && distinctCountInGroup > group.maxDistinct) {
            errors.add(
                ValidationError(
                    ruleId = group.id,
                    message = "${group.name} exceeds maximum distinct options of ${group.maxDistinct}"
                )
            )
        }

        // Group maxPerOption
        if (group.maxPerOption > 0) {
            for (option in selectedInGroup) {
                val qty = selectedOptionsMap[option.id] ?: 0
                if (qty > group.maxPerOption) {
                    errors.add(
                        ValidationError(
                            ruleId = group.id,
                            message = "${option.name} max limit is ${group.maxPerOption}"
                        )
                    )
                }
            }
        }
    }

    // Check for options selected from non-applicable groups for this product
    val applicableOptionIds = applicableGroups.flatMap { it.options.map { opt -> opt.id } }.toSet()
    for (optionId in selectedOptionsMap.keys) {
        if (!applicableOptionIds.contains(optionId)) {
            val option = allOptionsMap[optionId]
            errors.add(
                ValidationError(
                    ruleId = optionId,
                    message = "${option?.name ?: optionId} is not allowed for ${product.name}"
                )
            )
        }
    }

    // 3. Rules (requires & excludes)
    for (rule in catalog.rules) {
        val sourceQty = selectedOptionsMap[rule.sourceOptionId] ?: 0
        if (sourceQty > 0) {
            val sourceOption = allOptionsMap[rule.sourceOptionId]
            val sourceName = sourceOption?.name ?: rule.sourceOptionId

            if (rule.type.equals("requires", ignoreCase = true)) {
                val hasTarget = rule.targetOptionIds.any { (selectedOptionsMap[it] ?: 0) > 0 }
                if (!hasTarget) {
                    val targetNames = rule.targetOptionIds.map { allOptionsMap[it]?.name ?: it }.joinToString(" or ")
                    errors.add(
                        ValidationError(
                            ruleId = rule.id,
                            message = "$sourceName requires at least one of [$targetNames]"
                        )
                    )
                }
            } else if (rule.type.equals("excludes", ignoreCase = true)) {
                val selectedExcludedTargets = rule.targetOptionIds.filter { (selectedOptionsMap[it] ?: 0) > 0 }
                if (selectedExcludedTargets.isNotEmpty()) {
                    val targetNames = selectedExcludedTargets.map { allOptionsMap[it]?.name ?: it }.joinToString(", ")
                    errors.add(
                        ValidationError(
                            ruleId = rule.id,
                            message = "$sourceName excludes [$targetNames]"
                        )
                    )
                }
            }
        }
    }

    return errors
}
