package com.example.mentalmathtrainer.data

import android.content.Context
import com.example.mentalmathtrainer.model.AttemptRecord
import com.example.mentalmathtrainer.model.Operator
import com.example.mentalmathtrainer.model.Question
import org.json.JSONArray
import org.json.JSONObject

class RecordStorage(context: Context) {
    private val prefs = context.getSharedPreferences("mental_math_prefs", Context.MODE_PRIVATE)

    fun loadRecords(): List<AttemptRecord> {
        val raw = prefs.getString(KEY_RECORDS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = ArrayList<AttemptRecord>(arr.length())
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val op = Operator.valueOf(obj.getString("op"))
                val q = Question(obj.getInt("a"), obj.getInt("b"), op)
                val relErr = if (obj.isNull("relErr")) null else obj.getDouble("relErr")
                list.add(
                    AttemptRecord(
                        question = q,
                        userAnswer = obj.getDouble("userAnswer"),
                        userAnswerText = obj.optString("userAnswerText", obj.getDouble("userAnswer").toString()),
                        isCorrect = obj.getBoolean("isCorrect"),
                        relativeErrorPercent = relErr,
                        elapsedMs = obj.getLong("elapsedMs"),
                        timestampMs = obj.getLong("timestampMs")
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecords(records: List<AttemptRecord>) {
        // 保留最近 500 条记录，防止存储无限增长
        val trimmed = if (records.size > 500) records.takeLast(500) else records
        val arr = JSONArray()
        for (rec in trimmed) {
            val obj = JSONObject().apply {
                put("a", rec.question.a)
                put("b", rec.question.b)
                put("op", rec.question.op.name)
                put("userAnswer", rec.userAnswer)
                put("userAnswerText", rec.userAnswerText)
                put("isCorrect", rec.isCorrect)
                if (rec.relativeErrorPercent == null) {
                    put("relErr", JSONObject.NULL)
                } else {
                    put("relErr", rec.relativeErrorPercent)
                }
                put("elapsedMs", rec.elapsedMs)
                put("timestampMs", rec.timestampMs)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_RECORDS, arr.toString()).apply()
    }

    fun clearRecords() {
        prefs.edit().remove(KEY_RECORDS).apply()
    }

    companion object {
        private const val KEY_RECORDS = "attempt_records_v1"
    }
}
