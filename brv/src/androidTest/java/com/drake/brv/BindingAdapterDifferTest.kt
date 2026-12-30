package com.drake.brv

import androidx.recyclerview.widget.RecyclerView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.drake.brv.listener.ItemDifferCallback
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BindingAdapterDifferTest {
    @Test
    fun insertAndRemoveModelsAfterHeaders() = onMainThread {
        val adapter = BindingAdapter().apply {
            addHeader("first header")
            addHeader("second header")
            addFooter("footer")
            models = listOf("first", "last")
        }
        val updates = RecordingObserver().also(adapter::registerAdapterDataObserver)

        adapter.setDifferModels(listOf("first", "inserted", "last"))
        adapter.setDifferModels(listOf("first", "last"))

        assertEquals(listOf("insert 3 1", "remove 3 1"), updates.events)
    }

    @Test
    fun moveOffsetsBothPositions() = onMainThread {
        val adapter = BindingAdapter().apply {
            addHeader("header")
            models = listOf("first", "middle", "last")
        }
        val updates = RecordingObserver().also(adapter::registerAdapterDataObserver)

        adapter.setDifferModels(listOf("last", "first", "middle"))

        assertEquals(listOf("move 3 1 1"), updates.events)
    }

    @Test
    fun changeKeepsPayloadAndUsesAdapterPosition() = onMainThread {
        val payload = Any()
        val adapter = BindingAdapter().apply {
            addHeader("header")
            models = listOf("old content")
            itemDifferCallback = object : ItemDifferCallback {
                override fun areItemsTheSame(oldItem: Any, newItem: Any) = true
                override fun getChangePayload(oldItem: Any, newItem: Any) = payload
            }
        }
        val updates = RecordingObserver().also(adapter::registerAdapterDataObserver)
        var eventsAtCommit: List<String>? = null

        adapter.setDifferModels(listOf("new content"), commitCallback = Runnable {
            eventsAtCommit = updates.events.toList()
        })

        assertEquals(listOf("change 1 1"), eventsAtCommit)
        assertSame(payload, updates.payload)
    }

    @Test
    fun insertUsesModelPositionWithoutHeaders() = onMainThread {
        val adapter = BindingAdapter().apply { models = listOf("first") }
        val updates = RecordingObserver().also(adapter::registerAdapterDataObserver)

        adapter.setDifferModels(listOf("first", "last"))

        assertEquals(listOf("insert 1 1"), updates.events)
    }

    private class RecordingObserver : RecyclerView.AdapterDataObserver() {
        val events = mutableListOf<String>()
        var payload: Any? = null

        override fun onItemRangeInserted(positionStart: Int, itemCount: Int) {
            events.add("insert $positionStart $itemCount")
        }

        override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) {
            events.add("remove $positionStart $itemCount")
        }

        override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) {
            events.add("move $fromPosition $toPosition $itemCount")
        }

        override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) {
            events.add("change $positionStart $itemCount")
            this.payload = payload
        }
    }

    private fun onMainThread(block: () -> Unit) {
        var result: Result<Unit>? = null
        InstrumentationRegistry.getInstrumentation().runOnMainSync { result = runCatching(block) }
        result!!.getOrThrow()
    }
}
