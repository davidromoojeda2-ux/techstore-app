package com.techstore.core.designsystem.component

import androidx.annotation.DrawableRes
import com.techstore.core.designsystem.R

/** Dibujos de una línea, los mismos que en la web. Son decorativos: el nombre lo pone quien los usa. */
enum class TechstoreIcon(
    @param:DrawableRes internal val drawable: Int,
) {
    Lock(R.drawable.ic_lock),
    Offline(R.drawable.ic_offline),
    Store(R.drawable.ic_store),
}
