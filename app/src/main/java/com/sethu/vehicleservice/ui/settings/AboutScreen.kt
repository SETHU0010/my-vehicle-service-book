package com.sethu.vehicleservice.ui.settings

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sethu.vehicleservice.BuildConfig
import com.sethu.vehicleservice.R
import com.sethu.vehicleservice.domain.DueStatus
import com.sethu.vehicleservice.ui.common.BackTopBar
import com.sethu.vehicleservice.ui.common.SectionTitle
import com.sethu.vehicleservice.ui.common.StatusPill

@Composable
fun AboutScreen(onBack: () -> Unit) {
    Scaffold(topBar = { BackTopBar("About", onBack) }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xFF1565C0)),
            )
            Text("My Vehicle Service Book", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Version ${BuildConfig.VERSION_NAME}", color = MaterialTheme.colorScheme.onSurfaceVariant)

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("What this app does")
                    Text("Keep track of oil changes, services, part changes and repairs for your bikes and scooty.")
                    Text("Works fully offline. There is no login, and your data stays on this phone.")
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("What the colours mean")
                    StatusPill(DueStatus.OK)
                    Text("Everything is fine.")
                    StatusPill(DueStatus.DUE_SOON)
                    Text("Service is coming up soon (within the km or days you set).")
                    StatusPill(DueStatus.OVERDUE)
                    Text("Service is late. Please get it done.")
                }
            }
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("Tips")
                    Text("• Update the km from the vehicle page often, so reminders stay correct.")
                    Text("• The next due is based on km or months, whichever comes first.")
                    Text("• Adding \"Engine oil\" in a part change also counts as an oil change.")
                    Text("• Save a backup from Settings now and then.")
                }
            }
        }
    }
}
