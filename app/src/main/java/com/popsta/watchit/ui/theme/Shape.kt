package com.popsta.watchit.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** The corner scale: small things 8 to 14, groups and cards 20, whatever joins an edge of the screen 24. */
val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

/** The one shape behind icons, play marks and small pictures: the logo's rounded square, at any size. */
val BadgeShape = RoundedCornerShape(percent = 30)
