package com.bridgeguard.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bridgeguard.app.domain.model.InstalledAppEntry
import com.bridgeguard.app.domain.model.NotificationExclusionManager
import java.util.Locale

private enum class AppExclusionFilter(val labelEn: String, val labelKo: String) {
    ALL("All Apps", "전체 앱"),
    EXCLUDED("Excluded", "제외됨"),
    CAMERA_MONITOR("Camera & Monitor", "카메라·모니터링"),
    RECENT("Recent", "최근 알림")
}

/**
 * Dialog allowing users to choose apps (such as camera, CCTV, baby monitor, or trusted tools)
 * to ignore in [BridgeGuardNotificationListenerService].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExcludedAppsDialog(
    isKorean: Boolean,
    onDismiss: () -> Unit,
    onChanged: () -> Unit = {}
) {
    val context = LocalContext.current
    var apps by remember { mutableStateOf(NotificationExclusionManager.loadSelectableApps(context)) }
    var searchQuery by remember { mutableStateOf("") }
    var customPackageInput by remember { mutableStateOf("") }
    var activeFilter by remember { mutableStateOf(AppExclusionFilter.ALL) }

    val excludedCount = apps.count { it.isExcluded }

    val filtered = remember(apps, searchQuery, activeFilter) {
        val q = searchQuery.trim().lowercase(Locale.ROOT)
        apps.filter { entry ->
            val matchesFilter = when (activeFilter) {
                AppExclusionFilter.ALL -> true
                AppExclusionFilter.EXCLUDED -> entry.isExcluded
                AppExclusionFilter.CAMERA_MONITOR -> entry.isCameraOrMonitor
                AppExclusionFilter.RECENT -> entry.isRecentlyObserved
            }
            val matchesQuery = q.isEmpty() ||
                entry.appName.lowercase(Locale.ROOT).contains(q) ||
                entry.packageName.lowercase(Locale.ROOT).contains(q)
            matchesFilter && matchesQuery
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgColors.DeepBg,
        title = {
            Column {
                Text(
                    text = if (isKorean) "알림 스캔 제외 앱 (허용 목록)" else "Notification Exclusion List",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary
                )
                Text(
                    text = if (isKorean)
                        "카메라·CCTV·모니터링 앱 등 스캔하지 않을 앱을 선택하세요 (${excludedCount}개 제외됨)"
                    else
                        "Select apps like camera or monitoring apps to ignore (${excludedCount} excluded)",
                    fontSize = 11.sp,
                    color = BgColors.TextSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    placeholder = {
                        Text(
                            text = if (isKorean) "앱 이름 또는 패키지 검색..." else "Search app or package name...",
                            fontSize = 12.sp,
                            color = BgColors.TextMuted
                        )
                    },
                    colors = TextFieldDefaults.outlinedTextFieldColors(
                        textColor = BgColors.TextPrimary,
                        containerColor = BgColors.CardBg,
                        focusedBorderColor = BgColors.Purple,
                        unfocusedBorderColor = BgColors.CardBorder,
                        cursorColor = BgColors.Purple
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AppExclusionFilter.values().toList()) { filter ->
                        val selected = filter == activeFilter
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) BgColors.Purple else BgColors.CardBgAlt)
                                .border(
                                    1.dp,
                                    if (selected) BgColors.Purple else BgColors.CardBorder,
                                    RoundedCornerShape(16.dp)
                                )
                                .clickable { activeFilter = filter }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            val label = if (isKorean) filter.labelKo else filter.labelEn
                            val text = if (filter == AppExclusionFilter.EXCLUDED) "$label ($excludedCount)" else label
                            Text(
                                text = text,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else BgColors.TextSecondary
                            )
                        }
                    }
                }

                // Manual package addition for hidden background services
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedTextField(
                        value = customPackageInput,
                        onValueChange = { customPackageInput = it },
                        singleLine = true,
                        placeholder = {
                            Text(
                                text = if (isKorean) "패키지명 직접 추가 (예: com.sec.android.app.camera)" else "Add package ID (e.g. com.tp_link.tapo)",
                                fontSize = 11.sp,
                                color = BgColors.TextMuted
                            )
                        },
                        colors = TextFieldDefaults.outlinedTextFieldColors(
                            textColor = BgColors.TextPrimary,
                            containerColor = BgColors.CardBg,
                            focusedBorderColor = BgColors.Purple,
                            unfocusedBorderColor = BgColors.CardBorder,
                            cursorColor = BgColors.Purple
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = {
                            val pkg = customPackageInput.trim()
                            if (pkg.isNotEmpty()) {
                                NotificationExclusionManager.setAppExcluded(context, pkg, true)
                                apps = NotificationExclusionManager.loadSelectableApps(context)
                                customPackageInput = ""
                                onChanged()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BgColors.Purple),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(text = if (isKorean) "추가" else "Add", fontSize = 11.sp, color = Color.White)
                    }
                }

                if (filtered.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BgColors.CardBg, RoundedCornerShape(12.dp))
                            .border(1.dp, BgColors.CardBorder, RoundedCornerShape(12.dp))
                            .padding(16.dp)
                    ) {
                        Text(
                            text = if (isKorean)
                                "일치하는 앱이 없습니다. 위의 입력란에 패키지명을 직접 추가할 수 있습니다."
                            else
                                "No matching apps found. You can also add a package ID manually above.",
                            fontSize = 12.sp,
                            color = BgColors.TextSecondary
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 310.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { entry ->
                            ExcludedAppRow(
                                entry = entry,
                                isKorean = isKorean,
                                onToggle = { checked ->
                                    NotificationExclusionManager.setAppExcluded(
                                        context,
                                        entry.packageName,
                                        checked
                                    )
                                    apps = NotificationExclusionManager.loadSelectableApps(context)
                                    onChanged()
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isKorean) "완료" else "Done",
                    fontWeight = FontWeight.Bold,
                    color = BgColors.Purple
                )
            }
        }
    )
}

@Composable
private fun ExcludedAppRow(
    entry: InstalledAppEntry,
    isKorean: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (entry.isExcluded) Color(0xFF1A2238) else BgColors.CardBg)
            .border(
                1.dp,
                if (entry.isExcluded) BgColors.Purple.copy(alpha = 0.5f) else BgColors.CardBorder,
                RoundedCornerShape(12.dp)
            )
            .clickable { onToggle(!entry.isExcluded) }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = entry.appName,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = BgColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.isCameraOrMonitor) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF1F2B44), RoundedCornerShape(5.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (isKorean) "카메라·모니터" else "Cam/Monitor",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF93C5FD)
                        )
                    }
                } else if (entry.isRecentlyObserved) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFF192B24), RoundedCornerShape(5.dp))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = if (isKorean) "최근 알림" else "Recent",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = BgColors.Green
                        )
                    }
                }
            }
            Text(
                text = entry.packageName,
                fontSize = 10.sp,
                color = BgColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = entry.isExcluded,
            onCheckedChange = onToggle,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = BgColors.Purple,
                uncheckedThumbColor = BgColors.TextSecondary,
                uncheckedTrackColor = BgColors.CardBgAlt,
                uncheckedBorderColor = BgColors.CardBorder
            )
        )
    }
}
