package app.fokuskutusu

import android.content.Context

/**
 * Manual dependency container. Kept deliberately simple instead of a DI framework:
 * the object graph is small and this keeps the build fast and dependency-free.
 */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
}
