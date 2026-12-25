package com.example.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object AppShapes {
  val Pill = CircleShape
  val FloatingButton = RoundedCornerShape(18.dp)
  val Card = RoundedCornerShape(16.dp)
  val Island = RoundedCornerShape(24.dp)
  val InnerChip = RoundedCornerShape(14.dp)
  val SearchBar = RoundedCornerShape(24.dp)
  val OverflowMenu = RoundedCornerShape(18.dp)
  val MenuItem = RoundedCornerShape(10.dp)
  val Dialog = RoundedCornerShape(28.dp)
  val BottomSheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
  val NavBarPill = RoundedCornerShape(24.dp)
}

val SiliconShapes = Shapes(
  extraSmall = RoundedCornerShape(10.dp),
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(16.dp),
  extraLarge = RoundedCornerShape(28.dp),
)
