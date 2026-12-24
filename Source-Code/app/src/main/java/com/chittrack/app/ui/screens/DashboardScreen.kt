package com.chittrack.app.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.chittrack.app.ui.components.SectionCard
import com.chittrack.app.ui.state.ChitTrackUiState
import com.chittrack.app.ui.theme.BlueContainer
import com.chittrack.app.ui.theme.BlueDark
import com.chittrack.app.ui.theme.BluePrimary
import com.chittrack.app.ui.theme.CardBorder
import com.chittrack.app.ui.theme.PaidGreen
import com.chittrack.app.ui.theme.PaidGreenBg
import com.chittrack.app.ui.theme.PendingRed
import com.chittrack.app.ui.theme.PendingRedBg
import com.chittrack.app.ui.theme.SurfaceWhite
import com.chittrack.app.ui.theme.TextSecondary
import com.chittrack.app.util.Formatters

@Composable
fun DashboardScreen(
    state: ChitTrackUiState,
    onNavigateGroups: () -> Unit,
    onNavigateMembers: () -> Unit,
    onNavigatePayments: () -> Unit,
    onNavigateAuctions: () -> Unit,
    onNavigateReminders: () -> Unit,
    onNavigateHistory: () -> Unit
) {
    val dash = state.dashboard
    val progress = if (dash.monthlyExpected > 0.0) {
        (dash.monthlyCollected / dash.monthlyExpected).toFloat().coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.verticalGradient(listOf(BlueDark, BluePrimary)))
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column {
                    Text(
                        text = "ChitTrack",
                        style = MaterialTheme.typography.headlineSmall,
                        color = SurfaceWhite
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Chit Funds & Savings Manager • ${Formatters.formatMonthDisplay(dash.currentMonthKey)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SurfaceWhite.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite.copy(alpha = 0.14f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigatePayments)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Monthly Collection",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SurfaceWhite.copy(alpha = 0.9f)
                                )
                                Icon(
                                    Icons.Default.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = SurfaceWhite
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = Formatters.formatCurrency(dash.monthlyCollected),
                                style = MaterialTheme.typography.headlineSmall,
                                color = SurfaceWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "of ${Formatters.formatCurrency(dash.monthlyExpected)} expected this month",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SurfaceWhite.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(6.dp)),
                                color = Color(0xFF90CAF9),
                                trackColor = SurfaceWhite.copy(alpha = 0.25f)
                            )
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Overview",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Total Groups",
                        value = dash.totalGroups.toString(),
                        subtitle = "${dash.activeGroups} active",
                        icon = Icons.Default.Groups,
                        iconTint = BluePrimary,
                        iconBg = BlueContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateGroups
                    )
                    MetricCard(
                        title = "Total Members",
                        value = dash.totalMembers.toString(),
                        subtitle = "Active members",
                        icon = Icons.Default.People,
                        iconTint = BluePrimary,
                        iconBg = BlueContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateMembers
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Paid Members",
                        value = dash.paidMembersCount.toString(),
                        subtitle = "This month",
                        icon = Icons.Default.CheckCircle,
                        iconTint = PaidGreen,
                        iconBg = PaidGreenBg,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigatePayments
                    )
                    MetricCard(
                        title = "Pending Payments",
                        value = dash.pendingPaymentsCount.toString(),
                        subtitle = "Awaiting payment",
                        icon = Icons.Default.Schedule,
                        iconTint = PendingRed,
                        iconBg = PendingRedBg,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigatePayments
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "Overdue Payments",
                        value = dash.overduePaymentsCount.toString(),
                        subtitle = Formatters.formatCurrency(dash.overdueTotalAmount),
                        icon = Icons.Default.Warning,
                        iconTint = PendingRed,
                        iconBg = PendingRedBg,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateReminders
                    )
                    MetricCard(
                        title = "Auctions Done",
                        value = dash.completedAuctionsCount.toString(),
                        subtitle = "Completed turns",
                        icon = Icons.Default.Gavel,
                        iconTint = BluePrimary,
                        iconBg = BlueContainer,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateAuctions
                    )
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 6.dp)
                )
                QuickActionCard(
                    title = "Auctions & Payouts",
                    subtitle = "Record winning bids, turn numbers and member payouts",
                    icon = Icons.Default.Gavel,
                    tint = BluePrimary,
                    bg = BlueContainer,
                    onClick = onNavigateAuctions
                )
                QuickActionCard(
                    title = "Payment Reminders",
                    subtitle = "${state.overdueReminders.size} pending member(s) • Open WhatsApp reminder",
                    icon = Icons.Default.NotificationsActive,
                    tint = PendingRed,
                    bg = PendingRedBg,
                    onClick = onNavigateReminders
                )
                QuickActionCard(
                    title = "Record Monthly Payments",
                    subtitle = "Mark Paid or Pending with duplicate-payment protection",
                    icon = Icons.Default.Payments,
                    tint = PaidGreen,
                    bg = PaidGreenBg,
                    onClick = onNavigatePayments
                )
                QuickActionCard(
                    title = "Payment & Audit History",
                    subtitle = "Filter by group, member or month with reversal trail",
                    icon = Icons.Default.History,
                    tint = BluePrimary,
                    bg = BlueContainer,
                    onClick = onNavigateHistory
                )
            }
        }

        if (dash.totalGroups == 0) {
            item {
                SectionCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Text(
                        text = "Get started with ChitTrack",
                        style = MaterialTheme.typography.titleMedium,
                        color = BluePrimary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "1. Open Groups to create your first chit fund group.\n" +
                            "2. Add members from the Members tab.\n" +
                            "3. Track monthly contributions, auctions, payouts and WhatsApp reminders offline.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(iconBg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = iconTint,
                fontWeight = FontWeight.Bold
            )
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
    }
}

@Composable
private fun QuickActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    bg: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(bg, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            }
        }
    }
}
