package starx.app.gitdesk.data.local

import android.content.Context

object DraftStorage {
    private const val PREF_NAME = "gitdesk_drafts"

    val quickReplyTemplates = listOf(
        "LGTM 👍",
        "已收到，正在排查处理",
        "请补充复现步骤或错误日志",
        "已在最新提交修复，请验证"
    )

    fun load(context: Context, key: String): String {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(key, "")
            .orEmpty()
    }

    fun save(context: Context, key: String, value: String) {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        if (value.isBlank()) {
            prefs.edit().remove(key).apply()
        } else {
            prefs.edit().putString(key, value).apply()
        }
    }

    fun clear(context: Context, key: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(key)
            .apply()
    }
}
