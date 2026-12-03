package com.example.vidyora.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.firebase.UiState
import com.example.ui.theme.LuxuryAmber
import com.example.ui.theme.LuxuryCyan
import com.example.ui.theme.LuxuryEmerald
import com.example.ui.theme.LuxuryIndigo
import com.example.ui.theme.LuxuryRose
import com.example.ui.theme.LuxuryTextSecondary
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.VidyoraCardShape
import com.example.ui.theme.glassCardBorder
import com.example.ui.theme.glassCardColors

@Composable
fun ControlFinanceScreen(vm: ControlViewModel) {
    var subTab by remember { mutableIntStateOf(0) }
    Column(modifier = Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = subTab) {
            Tab(selected = subTab == 0, onClick = { subTab = 0 }, text = { Text("Payments & Orders") })
            Tab(selected = subTab == 1, onClick = { subTab = 1 }, text = { Text("Merchant Settlement") })
        }
        if (subTab == 0) {
            PaymentsCommandTab(vm)
        } else {
            MerchantSettlementGuideTab(vm)
        }
    }
}

@Composable
private fun PaymentsCommandTab(vm: ControlViewModel) {
    val paymentsState by vm.payments.collectAsStateWithLifecycle()
    val settingsState by vm.platformSettings.collectAsStateWithLifecycle()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val mode = (settingsState as? UiState.Success)?.data?.razorpayMode ?: "test"

    val capturedInr = payments.filter { it.status == "captured" || it.status == "settled" }.sumOf { it.amountInr }
    val pendingInr = payments.filter { it.status == "pending_verification" }.sumOf { it.amountInr }
    val refundedInr = payments.filter { it.status == "refunded" }.sumOf { it.amountInr }
    val estGatewayFeeInr = (capturedInr * 0.02).toLong()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryCyan)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CurrencyRupee, contentDescription = null, tint = LuxuryEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Razorpay Order Reconciliation", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "Gateway Mode: ${mode.uppercase()} • Captured/Settled: ₹$capturedInr • Pending Verification: ₹$pendingInr",
                        style = MaterialTheme.typography.bodySmall,
                        color = LuxuryTextSecondary
                    )
                    Text(
                        "Refunded: ₹$refundedInr • Estimated Provider Fee (~2%): ₹$estGatewayFeeInr • Net Settlement Est: ₹${(capturedInr - estGatewayFeeInr).coerceAtLeast(0L)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuxuryCyan
                    )
                }
            }
        }

        if (payments.isEmpty()) {
            item {
                Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder()) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("No Payment Orders Recorded", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Student upgrade orders initiated from Vidyora Learn appear here with order references for signature & webhook reconciliation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = LuxuryTextSecondary
                        )
                    }
                }
            }
        }

        items(payments, key = { it.id }) { pay ->
            var notesDraft by remember(pay.id, pay.notes) { mutableStateOf(pay.notes) }
            val badgeColor = when (pay.status) {
                "settled", "captured" -> LuxuryEmerald
                "refunded", "failed" -> LuxuryRose
                else -> LuxuryAmber
            }
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(badgeColor)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${pay.orderRef} • ₹${pay.amountInr}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text("${pay.userEmail} • ${pay.planId.uppercase()} (${pay.mode})", style = MaterialTheme.typography.labelSmall, color = LuxuryTextSecondary)
                        }
                        Surface(shape = RoundedCornerShape(50), color = badgeColor.copy(alpha = 0.2f)) {
                            Text(
                                pay.status.uppercase(),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = badgeColor
                            )
                        }
                    }
                    Text("Settlement Status: ${pay.settlementStatus}", style = MaterialTheme.typography.labelSmall, color = LuxuryCyan)

                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = { notesDraft = it },
                        label = { Text("Verification / Webhook Note") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.verifyAndUpdatePayment(
                                    pay,
                                    "captured",
                                    "queued_for_settlement",
                                    notesDraft.ifBlank { "Verified in Razorpay Dashboard" }
                                )
                            },
                            modifier = Modifier.weight(1f).testTag("verify_pay_${pay.id}"),
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryEmerald, contentColor = ObsidianBg)
                        ) { Text("Verify & Grant") }

                        Button(
                            onClick = {
                                vm.verifyAndUpdatePayment(
                                    pay,
                                    "settled",
                                    "settled_in_merchant_bank",
                                    notesDraft.ifBlank { "Confirmed settled in Razorpay payout report" }
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = LuxuryIndigo)
                        ) { Text("Mark Settled") }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { vm.verifyAndUpdatePayment(pay, "refunded", "refunded", notesDraft.ifBlank { "Refund processed" }) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Refund") }
                        OutlinedButton(
                            onClick = { vm.verifyAndUpdatePayment(pay, "failed", "not_settled", notesDraft.ifBlank { "Payment failed verification" }) },
                            modifier = Modifier.weight(1f)
                        ) { Text("Mark Failed") }
                    }
                }
            }
        }
    }
}

@Composable
private fun MerchantSettlementGuideTab(vm: ControlViewModel) {
    val settingsState by vm.platformSettings.collectAsStateWithLifecycle()
    val razorpayMode = (settingsState as? UiState.Success)?.data?.razorpayMode ?: "test"

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryAmber)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Info, contentDescription = null, tint = LuxuryAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("Important Settlement Honesty Notice", style = MaterialTheme.typography.titleMedium, color = LuxuryAmber)
                    }
                    Text(
                        "Current Razorpay Integration Mode: ${razorpayMode.uppercase()}. Test-mode payment orders never transfer funds into a bank account. Real payouts occur only after official Razorpay KYC verification and live merchant onboarding.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LuxuryTextSecondary
                    )
                }
            }
        }

        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder(LuxuryEmerald)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountBalance, contentDescription = null, tint = LuxuryEmerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Merchant Bank Settlement Checklist", style = MaterialTheme.typography.titleMedium)
                    }
                    SettlementStep(
                        "1. Complete Official Razorpay KYC",
                        "Sign in directly on dashboard.razorpay.com and submit PAN, business/individual entity proof, and GST details if applicable."
                    )
                    SettlementStep(
                        "2. Link & Verify Merchant Bank Account",
                        "Add your eligible settlement bank account inside the official Razorpay Merchant Dashboard (never store account passwords, UPI PINs, or card PINs in this app)."
                    )
                    SettlementStep(
                        "3. Configure Server-Side Order Creation & Webhooks",
                        "Deploy a trusted backend webhook endpoint verifying Razorpay HMAC-SHA256 signatures before transitioning orders to live mode."
                    )
                    SettlementStep(
                        "4. Reconcile T+2 Payouts",
                        "Track Razorpay payment gateway fees, GST on fees, and net bank UTR settlements in your Razorpay Settlements tab, then mirror confirmed UTR references here."
                    )
                }
            }
        }

        item {
            Card(shape = VidyoraCardShape, colors = glassCardColors(), border = glassCardBorder()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Security, contentDescription = null, tint = LuxuryCyan)
                        Spacer(Modifier.width(8.dp))
                        Text("Security & PCI-DSS Safeguard", style = MaterialTheme.typography.titleSmall)
                    }
                    Text(
                        "Vidyora Control stores only order IDs, amount, plan code, and reconciliation state in Firestore. Sensitive banking credentials remain strictly inside Razorpay's PCI-DSS compliant portal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = LuxuryTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettlementStep(title: String, detail: String) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LuxuryEmerald, modifier = Modifier.padding(top = 2.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = LuxuryTextSecondary)
        }
    }
}
