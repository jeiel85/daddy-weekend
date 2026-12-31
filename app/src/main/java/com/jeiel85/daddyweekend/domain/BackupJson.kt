package com.jeiel85.daddyweekend.domain

import com.jeiel85.daddyweekend.data.Child
import com.jeiel85.daddyweekend.data.Liked
import com.jeiel85.daddyweekend.data.Outing
import com.jeiel85.daddyweekend.data.Pack
import com.jeiel85.daddyweekend.data.Place
import com.jeiel85.daddyweekend.data.PlaceKind
import com.jeiel85.daddyweekend.data.Stop
import com.jeiel85.daddyweekend.data.WeekendData
import com.jeiel85.daddyweekend.data.Where
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

class BackupFormatException(message: String) : Exception(message)

/** 백업 파일 안의 기록. 읽을 때 앞뒤가 맞는지 확인해, 깨진 파일로 기록을 덮어쓰지 않게 한다. */
object BackupJson {
    private const val APP = "daddyweekend"
    private const val VERSION = 1
    private const val DAY = 24 * 60
    private val PHOTO = Regex("""[A-Za-z0-9_\-]{1,120}\.jpg""")

    fun write(data: WeekendData, exportedAt: Long): String = JSONObject()
        .put("app", APP).put("version", VERSION).put("exportedAt", exportedAt)
        .put("children", data.children.toJson { put("id", it.id).put("name", it.name).put("birth", it.birth) })
        .put("places", data.places.toJson { of(it) })
        .put("outings", data.outings.toJson { of(it) })
        .put("stops", data.stops.toJson { of(it) })
        .put("packs", data.packs.toJson { of(it) })
        .toString()

    fun read(text: String): WeekendData = try {
        val root = JSONObject(text)
        if (root.optString("app") != APP) throw BackupFormatException("이 앱에서 만든 백업 파일이 아니에요")
        if (root.getInt("version") > VERSION) throw BackupFormatException("더 새로운 버전에서 만든 백업이에요. 앱을 업데이트해 주세요")
        WeekendData(
            root.getJSONArray("children").map { Child(it.getLong("id"), it.getString("name"), it.getString("birth")) },
            root.getJSONArray("places").map(::place),
            root.getJSONArray("outings").map(::outing),
            root.getJSONArray("stops").map(::stop),
            root.getJSONArray("packs").map(::pack),
        ).also(::check)
    } catch (e: JSONException) {
        throw BackupFormatException("백업 파일이 깨졌거나 다른 파일이에요")
    } catch (e: IllegalArgumentException) {
        throw BackupFormatException("백업 파일의 내용이 올바르지 않아요")
    }

    /** 짜던 코스를 화면이 다시 만들어질 때까지 간직한다. */
    fun write(course: Course): String =
        JSONObject().put("outing", JSONObject().of(course.outing)).put("stops", course.stops.toJson { of(it) }).put("packs", course.packs.toJson { of(it) }).toString()

    fun course(text: String): Course = JSONObject(text).let { Course(outing(it.getJSONObject("outing")), it.getJSONArray("stops").map(::stop), it.getJSONArray("packs").map(::pack)) }

    fun write(place: Place): String = JSONObject().of(place).toString()
    fun place(text: String): Place = place(JSONObject(text))

    private fun JSONObject.of(p: Place) = put("id", p.id).put("name", p.name).put("kind", p.kind.name).put("address", p.address).put("link", p.link).put("inOut", p.inOut.name)
        .put("travel", p.travel).put("stay", p.stay).put("cost", p.cost).put("effort", p.effort).put("minAge", p.minAge).put("maxAge", p.maxAge).put("closed", p.closed)
        .put("open", p.open).put("close", p.close).put("booking", p.booking).put("pack", p.pack).put("memo", p.memo)

    private fun place(o: JSONObject) = Place(
        o.getLong("id"), o.getString("name"), PlaceKind.valueOf(o.getString("kind")), o.getString("address"), o.getString("link"), Where.valueOf(o.getString("inOut")),
        o.getInt("travel"), o.getInt("stay"), o.getInt("cost"), o.getInt("effort"), o.getInt("minAge"), o.getInt("maxAge"), o.getInt("closed"),
        o.getInt("open"), o.getInt("close"), o.getBoolean("booking"), o.getString("pack"), o.getString("memo"),
    )

    private fun JSONObject.of(o: Outing) = put("id", o.id).put("date", o.date).put("title", o.title).put("start", o.start).put("back", o.back).put("started", o.started).put("done", o.done)
        .put("cost", o.cost).put("memo", o.memo).put("photo", o.photo)

    private fun outing(o: JSONObject) = Outing(
        o.getLong("id"), o.getString("date"), o.getString("title"), o.getInt("start"), o.getInt("back"), o.getBoolean("started"), o.getBoolean("done"),
        o.getInt("cost"), o.getString("memo"), o.getString("photo"),
    )

    private fun JSONObject.of(s: Stop) = put("id", s.id).put("outingId", s.outingId).put("position", s.position).put("name", s.name).put("placeId", s.placeId).put("idea", s.idea)
        .put("travel", s.travel).put("stay", s.stay).put("fixed", s.fixed).put("left", s.left).put("meal", s.meal).put("note", s.note).put("liked", s.liked?.name.orEmpty())

    private fun stop(o: JSONObject) = Stop(
        o.getLong("id"), o.getLong("outingId"), o.getInt("position"), o.getString("name"), o.getLong("placeId"), o.getString("idea"), o.getInt("travel"), o.getInt("stay"),
        o.getInt("fixed"), o.getInt("left"), o.getBoolean("meal"), o.getString("note"), o.getString("liked").takeIf { it.isNotEmpty() }?.let(Liked::valueOf),
    )

    private fun JSONObject.of(p: Pack) = put("id", p.id).put("outingId", p.outingId).put("text", p.text).put("done", p.done)
    private fun pack(o: JSONObject) = Pack(o.getLong("id"), o.getLong("outingId"), o.getString("text"), o.getBoolean("done"))

    private fun check(data: WeekendData) {
        fun ids(list: List<Long>) = require(list.all { it > 0 } && list.toSet().size == list.size)
        ids(data.children.map { it.id }); ids(data.places.map { it.id }); ids(data.outings.map { it.id }); ids(data.stops.map { it.id }); ids(data.packs.map { it.id })
        val outings = data.outings.map { it.id }.toSet()
        require(data.children.all { it.name.isNotBlank() && DateInput.isValid(it.birth) })
        require(data.places.all {
            it.name.isNotBlank() && it.travel in 0..DAY && it.stay in 0..DAY && it.cost >= 0 && it.effort in 1..3 && it.minAge in 0..it.maxAge && it.closed in 0..127 &&
                it.open in -1 until DAY && it.close in -1..DAY
        })
        // 파일 이름에 경로가 섞이면 사진 폴더 밖에 쓰게 된다.
        require(data.outings.all { (it.date.isEmpty() || DateInput.isValid(it.date)) && it.start in 0 until DAY && it.back in 0..DAY && it.cost >= 0 && (it.photo.isEmpty() || PHOTO.matches(it.photo)) })
        require(data.photos.toSet().size == data.photos.size)
        require(data.stops.all { it.outingId in outings && it.travel in 0..DAY && it.stay in 0..DAY && it.fixed in -1 until DAY && it.left in -1 until DAY })
        require(data.packs.all { it.outingId in outings })
    }

    private fun <T> List<T>.toJson(fill: JSONObject.(T) -> JSONObject): JSONArray = JSONArray().also { array -> forEach { array.put(JSONObject().fill(it)) } }
    private fun <T> JSONArray.map(read: (JSONObject) -> T): List<T> = List(length()) { read(getJSONObject(it)) }
}
