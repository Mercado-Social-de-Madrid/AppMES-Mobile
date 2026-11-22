package net.mercadosocial.moneda.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import net.mercadosocial.moneda.features.nodes.domain.SocialProfile

/** Social network profiles as tappable logos (the node's in the drawer, an entity's in its detail). */
@Composable
fun SocialProfilesRow(profiles: List<SocialProfile>, onClick: (SocialProfile) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        profiles.forEach { profile ->
            IconButton(onClick = { onClick(profile) }) {
                // A profile without a logo, or whose logo fails to load, still shows something to tap.
                val placeholder = rememberVectorPainter(Icons.Filled.Share)
                AsyncImage(
                    model = profile.logoUrl,
                    contentDescription = profile.name,
                    fallback = placeholder,
                    error = placeholder,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
    }
}
