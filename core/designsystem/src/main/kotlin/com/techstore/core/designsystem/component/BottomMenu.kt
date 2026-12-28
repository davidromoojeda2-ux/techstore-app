package com.techstore.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.techstore.core.designsystem.theme.PillShape
import com.techstore.core.designsystem.theme.Spacing
import com.techstore.core.designsystem.theme.TechstoreColors
import com.techstore.core.designsystem.theme.TechstoreTheme

private val MenuHeight = 76.dp
private val TouchSize = 48.dp
private val IconSize = 28.dp

/** Un módulo del menú. Sin abrir se ve solo su dibujo, y TalkBack lee [name]. */
@Immutable
data class MenuModule(
    val icon: TechstoreIcon,
    val name: String,
)

/** Menú inferior: un dibujo por módulo, y el abierto en una píldora amarilla con su nombre. */
@Composable
fun BottomMenu(
    modules: List<MenuModule>,
    open: MenuModule,
    onOpen: (MenuModule) -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val safeSides = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
    Column(
        modifier
            .fillMaxWidth()
            .background(scheme.surface)
            .windowInsetsPadding(safeSides),
    ) {
        HorizontalDivider(color = scheme.surfaceVariant)
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(MenuHeight)
                    .padding(horizontal = Spacing.Sm)
                    .selectableGroup(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            modules.forEach { module ->
                val touch =
                    Modifier
                        .clip(PillShape)
                        .selectable(module == open, role = Role.Tab, onClick = { onOpen(module) })
                if (module == open) {
                    // Los dibujos miden primero: un nombre largo o la letra al doble no los empuja afuera
                    OpenModule(module.name, Modifier.weight(1f, fill = false).then(touch))
                } else {
                    ClosedModule(module, touch)
                }
            }
        }
    }
}

@Composable
private fun OpenModule(
    name: String,
    modifier: Modifier,
) {
    val (container, content) = TechstoreColors.OpenModule
    Box(
        modifier = modifier.background(container).height(TouchSize).padding(horizontal = Spacing.Lg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = name,
            color = content,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleSmall,
        )
    }
}

@Composable
private fun ClosedModule(
    module: MenuModule,
    modifier: Modifier,
) {
    Box(modifier.size(TouchSize), contentAlignment = Alignment.Center) {
        Icon(
            painter = painterResource(module.icon.drawable),
            contentDescription = module.name,
            modifier = Modifier.size(IconSize),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true, widthDp = 412)
@Composable
private fun BottomMenuPreview() {
    val inventory = MenuModule(TechstoreIcon.Store, "Inventario")
    val modules = listOf(MenuModule(TechstoreIcon.Lock, "Garantías"), inventory)
    TechstoreTheme { BottomMenu(modules, open = inventory, onOpen = {}) }
}
