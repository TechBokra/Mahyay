package com.mahyay.core.content

import com.mahyay.core.model.SourcedText

/** A missing status means the source ID was not registered. Never include the text in diagnostics. */
data class Violation(val index: Int, val sourceId: String, val commercialUse: CommercialUse?)

class ContentGuard(private val registry: SourceRegistry) {
    fun violations(items: List<SourcedText>): List<Violation> =
        items.mapIndexedNotNull { index, item ->
            val status = registry[item.sourceId]?.commercialUse
            if (status == CommercialUse.Allowed) null else Violation(index, item.sourceId, status)
        }
}
