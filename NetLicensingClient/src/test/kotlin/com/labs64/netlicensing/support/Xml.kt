package com.labs64.netlicensing.support

/** Builds NetLicensing XML responses for tests. */
object Xml {
    private const val NS = "http://netlicensing.labs64.com/schema/context"

    /** A property list or nested list of an item. */
    class ListNode(
        val name: String,
        val properties: Map<String, String> = emptyMap(),
        val lists: List<ListNode> = emptyList(),
    )

    fun item(
        type: String,
        properties: Map<String, String>,
        lists: List<ListNode> = emptyList(),
    ): String =
        buildString {
            append("<item type=\"").append(type).append("\">")
            properties.forEach { (name, value) -> append(property(name, value)) }
            lists.forEach { append(list(it)) }
            append("</item>")
        }

    private fun property(
        name: String,
        value: String,
    ) = "<property name=\"${escape(name)}\">${escape(value)}</property>"

    private fun list(node: ListNode): String =
        buildString {
            append("<list name=\"").append(escape(node.name)).append("\">")
            node.properties.forEach { (name, value) -> append(property(name, value)) }
            node.lists.forEach { append(list(it)) }
            append("</list>")
        }

    /** A response envelope with items and optional paging attributes. */
    fun envelope(
        vararg items: String,
        paging: Boolean = false,
        ttl: String? = null,
        id: String? = null,
    ): String {
        val ttlAttr = ttl?.let { " ttl=\"$it\"" } ?: ""
        val idAttr = id?.let { " id=\"$it\"" } ?: ""
        val pagingAttrs =
            if (paging) {
                " pagenumber=\"0\" itemsnumber=\"${items.size}\" totalpages=\"1\" totalitems=\"${items.size}\" hasnext=\"false\""
            } else {
                ""
            }
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><netlicensing xmlns=\"$NS\"$ttlAttr$idAttr><infos/>" +
            "<items$pagingAttrs>${items.joinToString("")}</items></netlicensing>"
    }

    /** An error response with one info. */
    fun error(
        id: String,
        message: String,
        type: String = "ERROR",
    ): String =
        "<?xml version=\"1.0\" encoding=\"UTF-8\"?><netlicensing xmlns=\"$NS\"><infos>" +
            "<info id=\"$id\" type=\"$type\">${escape(message)}</info></infos><items/></netlicensing>"

    private fun escape(text: String) =
        text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
}
