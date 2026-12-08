package com.oneorigin.originagent

import com.oneorigin.originagent.domain.Intent
import com.oneorigin.originagent.harness.Planner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlannerTest {
    private val planner = Planner()

    @Test
    fun `plan uses model generation step when generation is enabled`() {
        val plan = planner.plan(Intent("i_1", "Explain trustworthy execution"))
        assertEquals(1, plan.steps.size)
        assertEquals("engine.generate", plan.steps.single().toolId)
        assertEquals("Explain trustworthy execution", plan.steps.single().input["prompt"])
    }

    @Test
    fun `plan can be empty when generation is disabled`() {
        val plan = planner.plan(Intent("i_1", "hello"), includeGeneration = false)
        assertTrue(plan.steps.isEmpty())
    }
}
