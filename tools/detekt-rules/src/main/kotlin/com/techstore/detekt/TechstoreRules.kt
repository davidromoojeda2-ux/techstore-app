package com.techstore.detekt

import dev.detekt.api.RuleSet
import dev.detekt.api.RuleSetId
import dev.detekt.api.RuleSetProvider

class TechstoreRules : RuleSetProvider {
    override val ruleSetId = RuleSetId("techstore")

    override fun instance() = RuleSet(ruleSetId, listOf(::HardcodedText))
}
