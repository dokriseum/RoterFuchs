package de.roterfuchs.wahlkampf.aktionen

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.ui.graphics.vector.ImageVector
import de.roterfuchs.wahlkampf.data.AktionsTyp

val AktionsTyp.symbol: ImageVector
    get() = when (this) {
        AktionsTyp.INFOSTAND -> Icons.Outlined.Storefront
        AktionsTyp.HAUSTUER -> Icons.Outlined.MeetingRoom
        AktionsTyp.PLAKATE -> Icons.Outlined.Description
        AktionsTyp.VERTEILEN -> Icons.Outlined.Inventory2
        AktionsTyp.VERANSTALTUNG -> Icons.Outlined.Campaign
    }
