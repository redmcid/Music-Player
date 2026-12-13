package com.redmcid.musicplayer

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.widget.ScrollView
import android.widget.TextView

class CrashActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val text = findStackTrace()
        val view = TextView(this).apply {
            setTextIsSelectable(true)
            setText(text)
            setPadding(32, 32, 32, 32)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        }
        setContentView(ScrollView(this).apply { addView(view) })
    }

    private fun findStackTrace(): String {
        val trace = intent.getStringExtra(EXTRA_STACK_TRACE).orEmpty()
        val threadName = intent.getStringExtra(EXTRA_THREAD_NAME).orEmpty()
        return "Music Player crashed\n\nThread: $threadName\n\n$trace"
    }

    companion object {
        private const val EXTRA_THREAD_NAME = "thread_name"
        private const val EXTRA_STACK_TRACE = "stack_trace"

        fun start(context: Context, thread: Thread, error: Throwable) {
            val intent = Intent(context, CrashActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                putExtra(EXTRA_THREAD_NAME, thread.name)
                putExtra(EXTRA_STACK_TRACE, android.util.Log.getStackTraceString(error))
            }
            context.startActivity(intent)
        }
    }
}
