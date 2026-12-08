package com.oneorigin.originagent.harness

import com.oneorigin.originagent.domain.Intent
import com.oneorigin.originagent.domain.Plan
import com.oneorigin.originagent.domain.PlanStep
import com.oneorigin.originagent.util.Ids

/**
 * Plans a model-led run. Capability/tool steps may be added by future capability adapters,
 * The model is the primary intelligence; tools/capabilities are optional.
 */
class Planner {
    fun plan(intent: Intent, includeGeneration: Boolean = true): Plan {
        val steps = mutableListOf<PlanStep>()
        if (includeGeneration) {
            steps += PlanStep(
                id = Ids.next("step"),
                description = "Answer with the selected real AI model",
                toolId = "engine.generate",
                input = mapOf("prompt" to intent.text.trim())
            )
        }
        return Plan(
            id = Ids.next("plan"),
            intentId = intent.id,
            summary = if (steps.isEmpty()) "no-op" else steps.joinToString(" → ") { it.toolId },
            steps = steps
        )
    }
}
