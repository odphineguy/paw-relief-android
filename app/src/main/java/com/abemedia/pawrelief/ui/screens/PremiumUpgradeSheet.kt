package com.abemedia.pawrelief.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abemedia.pawrelief.billing.BillingManager

private val PremiumGold = Color(0xFFF59E0B)
private val BrandNavy = Color(0xFF102A4F)

@Composable
fun PremiumUpgradeSheet(
    billingManager: BillingManager,
    onDismiss: () -> Unit
) {
    val products by billingManager.products.collectAsState()
    val isLoading by billingManager.isLoading.collectAsState()
    val activity = LocalContext.current as? Activity

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Star icon
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PremiumGold.copy(alpha = 0.15f),
            modifier = Modifier.size(64.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.Star,
                    contentDescription = null,
                    tint = PremiumGold,
                    modifier = Modifier.size(36.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            "Paw Relief Premium",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = BrandNavy
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            "Unlock the full power of AI-driven insights",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Feature list
        PremiumFeatureRow(Icons.Default.AutoAwesome, "AI Symptom Analysis", "Pattern detection powered by AI")
        PremiumFeatureRow(Icons.Default.Pets, "Up to 8 Pets", "Manage your whole pack")
        PremiumFeatureRow(Icons.Default.Assessment, "AI Vet Reports", "Smart summaries for your vet")
        PremiumFeatureRow(Icons.Default.Insights, "Advanced Trends", "Deep correlation analysis")

        Spacer(modifier = Modifier.height(24.dp))

        // Purchase buttons
        val monthlyProduct = products.find { it.productId == BillingManager.PREMIUM_MONTHLY }
        val yearlyProduct = products.find { it.productId == BillingManager.PREMIUM_YEARLY }

        if (products.isEmpty()) {
            // Products not loaded yet or not configured in Play Console
            Button(
                onClick = { /* Products not available */ },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                enabled = false
            ) {
                Text("Loading plans...", fontWeight = FontWeight.Bold)
            }
        } else {
            yearlyProduct?.let { product ->
                val price = product.subscriptionOfferDetails?.firstOrNull()
                    ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice ?: ""
                Button(
                    onClick = { activity?.let { billingManager.launchPurchaseFlow(it, product) } },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                    enabled = !isLoading
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Text("$price / year (Best Value)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            monthlyProduct?.let { product ->
                val price = product.subscriptionOfferDetails?.firstOrNull()
                    ?.pricingPhases?.pricingPhaseList?.firstOrNull()?.formattedPrice ?: ""
                OutlinedButton(
                    onClick = { activity?.let { billingManager.launchPurchaseFlow(it, product) } },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isLoading
                ) {
                    Text("$price / month", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(onClick = { billingManager.restorePurchases() }) {
            Text("Restore Purchases", color = Color.Gray, fontSize = 14.sp)
        }
    }
}

@Composable
private fun PremiumFeatureRow(icon: ImageVector, title: String, subtitle: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = PremiumGold.copy(alpha = 0.1f),
            modifier = Modifier.size(40.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = PremiumGold, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(title, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
        }
    }
}
