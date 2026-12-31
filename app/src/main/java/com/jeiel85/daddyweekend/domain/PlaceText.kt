package com.jeiel85.daddyweekend.domain

/** 지도 앱에서 공유한 글에서 이름과 주소, 링크를 가려 읽는다. */
object PlaceText {
    data class Found(val name: String, val address: String, val link: String)

    private val LINK = Regex("""https?://\S+""")
    private val TAG = Regex("""^\[[^\]]*(?:지도|맵|map|Map)[^\]]*]\s*""")
    private val REGION = "서울|부산|대구|인천|광주|대전|울산|세종|경기|강원|충북|충남|충청|전북|전남|전라|경북|경남|경상|제주"
    private val ADDRESS = Regex("""^(?:$REGION)\S*\s+\S+.*""")

    fun read(text: String): Found {
        val link = LINK.find(text)?.value.orEmpty()
        val lines = text.replace(LINK, " ").lines().map { it.trim().replace(TAG, "").trim('"', '\'', ' ') }.filter { it.isNotEmpty() }
        val address = lines.drop(1).firstOrNull(ADDRESS::matches) ?: lines.firstOrNull(ADDRESS::matches).orEmpty()
        val name = lines.firstOrNull { it != address }.orEmpty()
        return Found(name.take(60), address.take(120), link)
    }
}
