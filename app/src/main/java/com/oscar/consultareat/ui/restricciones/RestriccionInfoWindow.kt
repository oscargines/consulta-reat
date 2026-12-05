package com.oscar.consultareat.ui.restricciones

import android.view.View
import android.widget.TextView
import com.oscar.consultareat.R
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.infowindow.InfoWindow

/**
 * Globo de osmdroid con la apariencia visual de las tarjetas de la aplicación.
 */
class RestriccionInfoWindow(
    mapView: MapView,
    private val titulo: String,
    private val tipo: String? = null,
    private val sentido: String? = null,
    private val incidencia: String? = null,
    private val onVerEnListado: (() -> Unit)? = null
) : InfoWindow(R.layout.globo_restriccion, mapView) {

    override fun onOpen(item: Any?) {
        val view = this.view
        view.findViewById<TextView>(R.id.globo_titulo).text = titulo
        bindRow(view, R.id.globo_tipo, tipo)
        bindRow(view, R.id.globo_sentido, sentido?.let { "Sentido: $it" })
        bindRow(view, R.id.globo_incidencia, incidencia)

        val accion = view.findViewById<TextView>(R.id.globo_accion)
        if (onVerEnListado == null) {
            accion.visibility = View.GONE
            view.setOnClickListener(null)
        } else {
            accion.visibility = View.VISIBLE
            accion.setOnClickListener { onVerEnListado.invoke() }
            view.setOnClickListener { onVerEnListado.invoke() }
        }
    }

    override fun onClose() = Unit

    private fun bindRow(root: View, id: Int, text: String?) {
        val row = root.findViewById<TextView>(id)
        if (text.isNullOrBlank()) {
            row.visibility = View.GONE
        } else {
            row.text = text
            row.visibility = View.VISIBLE
        }
    }
}
