package com.oscar.consultareat.data.restricciones.datex

import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.InputStream

internal data class XmlNode(
    val name: String,
    val attrs: Map<String, String> = emptyMap(),
    val text: StringBuilder = StringBuilder(),
    val children: MutableList<XmlNode> = mutableListOf()
) {
    fun atributo(nombre: String): String? =
        attrs[nombre] ?: attrs.entries.firstOrNull {
            it.key.substringAfter(':').equals(nombre, ignoreCase = true)
        }?.value

    fun tipo(): String? = atributo("type")

    fun valorSimple(): String? {
        val propio = text.toString().trim()
        if (propio.isNotEmpty()) return propio
        return descendientes("value").firstOrNull()?.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }

    fun textoCompleto(): String {
        val sb = StringBuilder()
        fun recorrer(nodo: XmlNode) {
            val propio = nodo.text.toString().trim()
            if (propio.isNotEmpty()) {
                if (sb.isNotEmpty()) sb.append(' ')
                sb.append(propio)
            }
            nodo.children.forEach(::recorrer)
        }
        recorrer(this)
        return sb.toString().trim()
    }

    fun hijos(nombre: String): List<XmlNode> =
        children.filter { it.name.equals(nombre, ignoreCase = true) }

    fun primerHijo(nombre: String): XmlNode? = hijos(nombre).firstOrNull()

    fun descendientes(nombre: String): List<XmlNode> =
        children.flatMap { hijo ->
            buildList {
                if (hijo.name.equals(nombre, ignoreCase = true)) add(hijo)
                addAll(hijo.descendientes(nombre))
            }
        }

    fun primerDescendiente(nombre: String): XmlNode? = descendientes(nombre).firstOrNull()

    fun textoHijo(nombre: String): String? =
        primerDescendiente(nombre)?.valorSimple()?.takeIf { it.isNotBlank() }
}

internal data class DocumentoDatex(
    val records: List<XmlNode>,
    val publicationTime: String?
)

internal object DatexXml {

    fun parsear(
        input: InputStream,
        nombreRegistro: String = "situationRecord",
        limite: Int? = null
    ): DocumentoDatex {
        val factory = XmlPullParserFactory.newInstance()
        factory.isNamespaceAware = false
        val parser = factory.newPullParser()
        parser.setInput(input, null)

        val records = mutableListOf<XmlNode>()
        var publicationTime: String? = null
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG) {
                val nombre = local(parser.name)
                if (nombre == "publicationTime" && publicationTime == null) {
                    publicationTime = parser.nextText().trim()
                } else if (nombre.equals(nombreRegistro, ignoreCase = true)) {
                    records += leerNodo(parser)
                    if (limite != null && records.size >= limite) break
                }
            }
            event = parser.next()
        }
        return DocumentoDatex(records, publicationTime)
    }

    private fun leerNodo(parser: XmlPullParser): XmlNode {
        val nodo = XmlNode(local(parser.name))
        val atributos = mutableMapOf<String, String>()
        for (i in 0 until parser.attributeCount) {
            val clave = local(parser.getAttributeName(i))
            atributos[clave] = parser.getAttributeValue(i).orEmpty()
        }
        val depth = parser.depth
        var event = parser.next()
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> nodo.children += leerNodo(parser)
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> nodo.text.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> if (parser.depth == depth) return XmlNode(
                    nodo.name,
                    atributos,
                    nodo.text,
                    nodo.children
                )
            }
            event = parser.next()
        }
        return XmlNode(nodo.name, atributos, nodo.text, nodo.children)
    }

    private fun local(nombre: String?): String =
        nombre.orEmpty().substringAfter(':').trim()
}
