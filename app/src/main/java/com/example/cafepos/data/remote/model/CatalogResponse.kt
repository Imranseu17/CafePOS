package com.example.cafepos.data.remote.model

import com.example.cafepos.domain.model.Catalog

data class CatalogResponse(
    val version: Int,
    val serverTime: Long,
    val catalog: Catalog
)
