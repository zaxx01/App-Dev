package com.example.core.util

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Fastfood
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.LocalHospital
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Subscriptions
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

object CategoryVisuals {
    fun iconFor(name: String): ImageVector {
        return when (name.lowercase()) {
            "gaji", "work" -> Icons.Rounded.Work
            "bisnis", "storefront" -> Icons.Rounded.Storefront
            "freelance", "laptop" -> Icons.Rounded.Laptop
            "hadiah", "card_giftcard" -> Icons.Rounded.CardGiftcard
            "investasi", "trending_up" -> Icons.Rounded.TrendingUp
            "bonus", "attach_money" -> Icons.Rounded.AttachMoney
            "makanan", "fastfood" -> Icons.Rounded.Fastfood
            "transportasi", "directions_car" -> Icons.Rounded.DirectionsCar
            "belanja", "shopping_bag" -> Icons.Rounded.ShoppingBag
            "pendidikan", "school" -> Icons.Rounded.School
            "hiburan", "movie" -> Icons.Rounded.Movie
            "kesehatan", "local_hospital" -> Icons.Rounded.LocalHospital
            "tagihan", "receipt_long" -> Icons.Rounded.ReceiptLong
            "kebutuhan pribadi", "savings" -> Icons.Rounded.Savings
            "langganan", "subscriptions" -> Icons.Rounded.Subscriptions
            "bank", "account_balance" -> Icons.Rounded.AccountBalance
            "tunai", "payments" -> Icons.Rounded.Payments
            "ewallet", "smartphone", "dana", "gopay", "ovo", "shopeepay" -> Icons.Rounded.Smartphone
            "wallet", "account_balance_wallet" -> Icons.Rounded.AccountBalanceWallet
            else -> Icons.Rounded.MoreHoriz
        }
    }

    fun colorFromHex(hex: String, fallback: Color = Color(0xFF059669)): Color {
        return runCatching {
            Color(android.graphics.Color.parseColor(hex))
        }.getOrDefault(fallback)
    }
}
