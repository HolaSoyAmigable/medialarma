package com.medialarma.app.data.sync

/**
 * Lo llaman los repositorios después de guardar un cambio en la base local. DataModule (Hilt) lo usa para
 * pedir una sincronización y reprogramar las alarmas.
 */
fun interface LocalChangeListener {
    fun onLocalChange()
}
