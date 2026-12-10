package com.agon.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PhotoAlbum
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.data.Photo

enum class PhotoAction {
    Favorite,
    Share,
    Details,
    Edit,
    Select,
    AddToAlbum,
    Hide,
    Delete,
}

private val MenuBg = Color(0xF22C2C2E)
private val MenuText = Color(0xFFF2F0EC)
private val MenuMuted = Color(0xFFB8B4AE)
private val MenuLine = Color(0x33FFFFFF)
private val MenuDelete = Color(0xFFFF8A80)

@Composable
fun PhotoContextMenu(
    photo: Photo,
    expanded: Boolean,
    favorited: Boolean,
    onDismiss: () -> Unit,
    onAction: (PhotoAction) -> Unit,
) {
    val tablet = LocalConfiguration.current.screenWidthDp >= 600
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        offset = DpOffset(8.dp, 4.dp),
        shape = RoundedCornerShape(22.dp),
        containerColor = MenuBg,
        tonalElevation = 0.dp,
        shadowElevation = 16.dp,
        modifier = Modifier.widthIn(min = if (tablet) 300.dp else 260.dp, max = if (tablet) 360.dp else 300.dp),
    ) {
        Text(
            text = photo.name.ifBlank { if (photo.isVideo) "Video" else "Photo" },
            color = MenuMuted,
            fontSize = 15.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        ContextRow(
            icon = if (favorited) Icons.Outlined.PushPin else Icons.Outlined.FavoriteBorder,
            label = if (favorited) "Unpin" else "Favorite",
            onClick = { onDismiss(); onAction(PhotoAction.Favorite) },
        )
        ContextRow(Icons.Outlined.Share, "Share") { onDismiss(); onAction(PhotoAction.Share) }
        ContextRow(Icons.Outlined.Info, "Details") { onDismiss(); onAction(PhotoAction.Details) }
        if (!photo.isVideo) {
            ContextRow(Icons.Outlined.Edit, "Edit") { onDismiss(); onAction(PhotoAction.Edit) }
        }
        ContextRow(Icons.Outlined.SelectAll, "Select") { onDismiss(); onAction(PhotoAction.Select) }
        HorizontalDivider(color = MenuLine, modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp))
        ContextRow(Icons.Outlined.PhotoAlbum, "Add to album") { onDismiss(); onAction(PhotoAction.AddToAlbum) }
        ContextRow(Icons.Outlined.VisibilityOff, "Hide") { onDismiss(); onAction(PhotoAction.Hide) }
        HorizontalDivider(color = MenuLine, modifier = Modifier.padding(vertical = 6.dp, horizontal = 12.dp))
        ContextRow(Icons.Outlined.Delete, "Delete", MenuDelete) { onDismiss(); onAction(PhotoAction.Delete) }
    }
}

@Composable
private fun ContextRow(
    icon: ImageVector,
    label: String,
    tint: Color = MenuText,
    onClick: () -> Unit,
) {
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = tint,
                fontSize = 16.sp,
                fontWeight = FontWeight.Normal,
            )
        },
        onClick = onClick,
        leadingIcon = {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.padding(start = 2.dp))
        },
        colors = MenuDefaults.itemColors(
            textColor = tint,
            leadingIconColor = tint,
        ),
    )
}
