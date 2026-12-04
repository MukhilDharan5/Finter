package com.finter.app.ui.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.graphics.shapes.RoundedPolygon

data class ShapeChoice(
    val key: String,
    val label: String,
)

data class IconChoice(
    val key: String,
    val label: String,
    val vector: ImageVector,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
object ExpressiveCatalog {

    val shapeChoices: List<ShapeChoice> = listOf(
        ShapeChoice("cookie9", "Cookie"),
        ShapeChoice("clover4", "Clover"),
        ShapeChoice("soft_burst", "Burst"),
        ShapeChoice("sunny", "Sunny"),
        ShapeChoice("arch", "Arch"),
        ShapeChoice("diamond", "Diamond"),
        ShapeChoice("heart", "Heart"),
        ShapeChoice("pill", "Pill"),
        ShapeChoice("flower", "Flower"),
        ShapeChoice("oval", "Oval"),
    )

    val iconChoices: List<IconChoice> = listOf(
        IconChoice("restaurant", "Food", Icons.Rounded.Restaurant),
        IconChoice("flight", "Travel", Icons.Rounded.Flight),
        IconChoice("home", "Home", Icons.Rounded.Home),
        IconChoice("palette", "Hobby", Icons.Rounded.Palette),
        IconChoice("shopping_cart", "Groceries", Icons.Rounded.ShoppingCart),
        IconChoice("bolt", "Utilities", Icons.Rounded.Bolt),
        IconChoice("favorite", "Health", Icons.Rounded.Favorite),
        IconChoice("coffee", "Coffee", Icons.Rounded.Coffee),
        IconChoice("directions_car", "Transport", Icons.Rounded.DirectionsCar),
        IconChoice("subscriptions", "Subs", Icons.Rounded.Subscriptions),
        IconChoice("sports_esports", "Gaming", Icons.Rounded.SportsEsports),
        IconChoice("music_note", "Music", Icons.Rounded.MusicNote),
        IconChoice("pets", "Pets", Icons.Rounded.Pets),
        IconChoice("work", "Salary", Icons.Rounded.Work),
        IconChoice("savings", "Savings", Icons.Rounded.Savings),
        IconChoice("account_balance", "Bank", Icons.Rounded.AccountBalance),
        IconChoice("card_giftcard", "Gift", Icons.Rounded.CardGiftcard),
    )

    val colorChoices: List<Long> = listOf(
        0xFFE06D53,
        0xFF3E8EED,
        0xFF7B61FF,
        0xFFF29D38,
        0xFF2EA87E,
        0xFF0097A7,
        0xFFD94F70,
        0xFF8D6E63,
        0xFFB25CE8,
        0xFF5C6BC0,
    )

    private val iconCache: Map<String, ImageVector> by lazy {
        iconChoices.associate { it.key to it.vector }
    }

    fun polygonFor(shapeKey: String): RoundedPolygon = when (shapeKey) {
        "cookie9" -> MaterialShapes.Cookie9Sided
        "clover4" -> MaterialShapes.Clover4Leaf
        "soft_burst" -> MaterialShapes.SoftBurst
        "sunny" -> MaterialShapes.Sunny
        "arch" -> MaterialShapes.Arch
        "diamond" -> MaterialShapes.Diamond
        "heart" -> MaterialShapes.Heart
        "pill" -> MaterialShapes.Pill
        "flower" -> MaterialShapes.Flower
        "oval" -> MaterialShapes.Oval
        else -> MaterialShapes.Cookie9Sided
    }

    @Composable
    fun rememberShape(shapeKey: String): Shape {
        val polygon = remember(shapeKey) { polygonFor(shapeKey) }
        return polygon.toShape()
    }

    fun iconFor(iconKey: String): ImageVector {
        return iconCache[iconKey] ?: Icons.Rounded.Restaurant
    }

    fun colorFromHex(colorHex: Long): Color = Color(colorHex)
}
