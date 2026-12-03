package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.CouponCode
import com.example.model.SubscriptionPackage
import com.example.model.UserProfile
import com.example.ui.theme.VgoAzureAccent
import com.example.ui.theme.VgoCoralPrimary
import com.example.ui.theme.VgoCrimsonError
import com.example.ui.theme.VgoEmeraldLive
import com.example.ui.theme.VgoObsidian
import com.example.ui.theme.VgoSurface
import com.example.ui.theme.VgoTextSecondary
import com.example.viewmodel.VgoDashboardData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AccountScreen(
  data: VgoDashboardData,
  activeProfileId: String,
  onSelectProfile: (UserProfile) -> Unit,
  onCreateProfile: (UserProfile) -> Unit,
  onUpdateLanguage: (String) -> Unit,
  onUpdateParentalPin: (String) -> Unit,
  onRegisterDevice: (String, String, String) -> Unit,
  onRemoveDevice: (String) -> Unit,
  onPurchasePackage: (SubscriptionPackage, CouponCode?, String) -> Unit,
  onSubmitTicket: (String, String, String, String) -> Unit,
  onSignOut: () -> Unit,
) {
  val account = data.account
  var showAddProfile by remember { mutableStateOf(false) }
  var showTicketDialog by remember { mutableStateOf(false) }
  var pinInput by remember(account?.parentalPinHash) { mutableStateOf(account?.parentalPinHash ?: "1234") }
  var couponInput by remember { mutableStateOf("") }
  var selectedPaymentMethod by remember { mutableStateOf("STRIPE_CARD") }
  var pairingCodeInput by remember { mutableStateOf("") }
  var generatedTvCode by remember { mutableStateOf("VGO-${(100..999).random()}") }
  val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

  val matchedCoupon = remember(couponInput, data.coupons) {
    data.coupons.firstOrNull { it.active && it.code.equals(couponInput.trim(), ignoreCase = true) }
  }

  LazyColumn(
    modifier = Modifier
      .fillMaxSize()
      .background(VgoObsidian),
    contentPadding = PaddingValues(20.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    item(key = "account_header") {
      Surface(
        color = VgoSurface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFF213654)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(18.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(account?.displayName ?: "VGO Viewer", style = MaterialTheme.typography.headlineSmall, color = Color.White)
            Text(account?.email ?: "", style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
              Surface(color = VgoEmeraldLive.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                Text(
                  text = "${account?.subscriptionTier ?: "Trial"} • ${account?.subscriptionStatus ?: "ACTIVE"}",
                  style = MaterialTheme.typography.labelSmall,
                  color = VgoEmeraldLive,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
              Surface(color = VgoAzureAccent.copy(alpha = 0.2f), shape = RoundedCornerShape(8.dp)) {
                Text(
                  text = account?.role ?: "SUBSCRIBER",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF38BDF8),
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
              }
            }
          }
          OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.testTag("sign_out_button"),
          ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = VgoCrimsonError)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Sign Out", color = VgoCrimsonError)
          }
        }
      }
    }

    // Profiles & Parental Control
    item(key = "profiles") {
      Surface(color = VgoSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Viewer Profiles & Parental PIN", style = MaterialTheme.typography.titleLarge, color = Color.White)
            TextButton(onClick = { showAddProfile = true }) {
              Icon(Icons.Default.Add, contentDescription = null)
              Text("Add Profile")
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(data.profiles, key = { it.id }) { prof ->
              val active = prof.id == activeProfileId
              Surface(
                color = if (active) VgoAzureAccent.copy(alpha = 0.25f) else Color(0xFF0A1424),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, if (active) VgoAzureAccent else Color(0xFF1F3554)),
                modifier = Modifier.clickable { onSelectProfile(prof) },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(32.dp)
                      .clip(CircleShape)
                      .background(if (prof.kidsProfile) VgoEmeraldLive else VgoCoralPrimary),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(prof.name.take(1).uppercase(), color = Color.White, fontWeight = FontWeight.Bold)
                  }
                  Column {
                    Text(prof.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                      if (prof.kidsProfile) "Kids • ${prof.maxAgeRating}" else "Adult • ${prof.maxAgeRating}",
                      style = MaterialTheme.typography.labelSmall,
                      color = VgoTextSecondary,
                    )
                  }
                }
              }
            }
          }

          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
              value = pinInput,
              onValueChange = { if (it.length <= 6) pinInput = it },
              label = { Text("Parental PIN") },
              leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null) },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(onClick = { onUpdateParentalPin(pinInput) }) {
              Text("Update PIN")
            }
          }
        }
      }
    }

    // Multi-Language Platform Selector
    item(key = "language") {
      Surface(color = VgoSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("App Language", style = MaterialTheme.typography.titleLarge, color = Color.White)
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(AppLanguage.entries) { lang ->
              FilterChip(
                selected = (account?.preferredLanguage ?: "en").equals(lang.code, ignoreCase = true),
                onClick = { onUpdateLanguage(lang.code) },
                label = { Text(lang.nativeName) },
              )
            }
          }
        }
      }
    }

    // Smart Device Activation & Limits
    item(key = "devices") {
      Surface(color = VgoSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.Devices, contentDescription = null, tint = VgoAzureAccent)
              Text(
                "Devices (${data.devices.size}/${account?.maxDevices ?: 4})",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
              )
            }
            OutlinedButton(onClick = { generatedTvCode = "VGO-${(100..999).random()}" }) {
              Text("TV Code: $generatedTvCode")
            }
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = pairingCodeInput,
              onValueChange = { pairingCodeInput = it.uppercase() },
              label = { Text("Enter TV Activation Code") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = {
                val code = pairingCodeInput.ifBlank { generatedTvCode }
                onRegisterDevice("Living Room Android TV", "ANDROID_TV", code)
                pairingCodeInput = ""
              }
            ) {
              Text("Pair TV")
            }
          }

          data.devices.forEach { dev ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFF0A1424))
                .padding(horizontal = 12.dp, vertical = 8.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column {
                Text("${dev.deviceName} (${dev.deviceType})", style = MaterialTheme.typography.bodyLarge, color = Color.White)
                Text("Code: ${dev.activationCode} • IP: ${dev.ipAddress}", style = MaterialTheme.typography.labelSmall, color = VgoTextSecondary)
              }
              IconButton(onClick = { onRemoveDevice(dev.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Remove Device", tint = VgoCrimsonError)
              }
            }
          }
        }
      }
    }

    // Subscription Packages & Payment Gateway
    item(key = "subscriptions") {
      Surface(color = VgoSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text("Subscription Plans & Coupons", style = MaterialTheme.typography.titleLarge, color = Color.White)
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = couponInput,
              onValueChange = { couponInput = it },
              label = { Text("Promo Coupon (try VGO20 or FESTIVAL5)") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            if (matchedCoupon != null) {
              Icon(Icons.Default.CheckCircle, contentDescription = "Valid Coupon", tint = VgoEmeraldLive)
            }
          }
          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("STRIPE_CARD", "ESEWA_KHALTI", "MANUAL_BANK")) { method ->
              FilterChip(
                selected = selectedPaymentMethod == method,
                onClick = { selectedPaymentMethod = method },
                label = { Text(method.replace("_", " ")) },
              )
            }
          }

          LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(data.packages.filter { it.active }, key = { it.id }) { pkg ->
              Surface(
                color = Color(0xFF0A1424),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VgoCoralPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.width(225.dp),
              ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                  Text(pkg.name, style = MaterialTheme.typography.titleMedium, color = Color.White)
                  Text(
                    if (pkg.priceUsd == 0.0) "FREE" else "$${String.format(Locale.US, "%.2f", pkg.priceUsd)} / ${pkg.durationDays}d",
                    style = MaterialTheme.typography.headlineSmall,
                    color = VgoCoralPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(pkg.description, style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary, maxLines = 2)
                  Text(
                    "${pkg.maxDevices} Devices • ${pkg.concurrentStreams} Streams" + if (pkg.includes4k) " • 4K" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF38BDF8),
                  )
                  Button(
                    onClick = { onPurchasePackage(pkg, matchedCoupon, selectedPaymentMethod) },
                    colors = ButtonDefaults.buttonColors(containerColor = VgoCoralPrimary),
                    modifier = Modifier.fillMaxWidth().testTag("buy_pkg_${pkg.planCode}"),
                  ) {
                    Text(if (pkg.priceUsd == 0.0) "Activate Trial" else "Subscribe")
                  }
                }
              }
            }
          }

          if (data.subscriptions.isNotEmpty()) {
            Text("Recent Invoices", style = MaterialTheme.typography.titleMedium, color = Color.White)
            data.subscriptions.take(4).forEach { sub ->
              Text(
                "${sub.invoiceNumber} • ${sub.packageName} • $${String.format(Locale.US, "%.2f", sub.amountUsd)} (${sub.paymentStatus}) • Exp ${dateFmt.format(Date(sub.expiresAtMs))}",
                style = MaterialTheme.typography.labelSmall,
                color = VgoTextSecondary,
              )
            }
          }
        }
      }
    }

    // Customer Support & FAQ
    item(key = "support") {
      Surface(color = VgoSurface, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(Icons.Default.SupportAgent, contentDescription = null, tint = VgoCoralPrimary)
              Text("Help Center & Support Tickets", style = MaterialTheme.typography.titleLarge, color = Color.White)
            }
            Button(onClick = { showTicketDialog = true }) { Text("New Ticket") }
          }
          data.tickets.forEach { t ->
            Surface(color = Color(0xFF0A1424), shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("${t.subject} [${t.status}]", style = MaterialTheme.typography.titleMedium, color = Color.White)
                Text(t.message, style = MaterialTheme.typography.bodyMedium, color = VgoTextSecondary)
                if (t.adminReply.isNotBlank()) {
                  Text("Admin Reply: ${t.adminReply}", style = MaterialTheme.typography.bodyMedium, color = VgoEmeraldLive)
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddProfile) {
    var name by remember { mutableStateOf("") }
    var kids by remember { mutableStateOf(false) }
    AlertDialog(
      onDismissRequest = { showAddProfile = false },
      title = { Text("Create Viewer Profile", color = Color.White) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile Name") }, singleLine = true)
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("Kids Profile (Restrict 18+)", color = Color.White)
            Switch(checked = kids, onCheckedChange = { kids = it })
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (name.isNotBlank()) {
            onCreateProfile(
              UserProfile(
                name = name.trim(),
                kidsProfile = kids,
                maxAgeRating = if (kids) "ALL" else "18+",
                pinProtected = kids,
              )
            )
            showAddProfile = false
          }
        }) { Text("Save") }
      },
      dismissButton = { TextButton(onClick = { showAddProfile = false }) { Text("Cancel") } },
    )
  }

  if (showTicketDialog) {
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("MEDIUM") }
    AlertDialog(
      onDismissRequest = { showTicketDialog = false },
      title = { Text("Submit Support Ticket", color = Color.White) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true)
          OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Describe your issue") }, minLines = 3)
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("LOW", "MEDIUM", "HIGH").forEach { p ->
              FilterChip(selected = priority == p, onClick = { priority = p }, label = { Text(p) })
            }
          }
        }
      },
      confirmButton = {
        Button(onClick = {
          if (subject.isNotBlank() && message.isNotBlank()) {
            onSubmitTicket(subject, "General", priority, message)
            showTicketDialog = false
          }
        }) { Text("Submit") }
      },
      dismissButton = { TextButton(onClick = { showTicketDialog = false }) { Text("Cancel") } },
    )
  }
}
