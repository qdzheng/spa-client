package com.zane.fwknopclient.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.zane.fwknopclient.model.SpaProfile
import com.zane.fwknopclient.ui.theme.*
import com.zane.fwknopclient.ui.viewmodel.KnockState
import com.zane.fwknopclient.ui.viewmodel.ProfileViewModel
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileListScreen(
    viewModel: ProfileViewModel,
    onAddProfile: () -> Unit,
    onEditProfile: (String) -> Unit,
    onScanQr: () -> Unit
) {
    val profiles by viewModel.profiles.collectAsState()
    val defaultProfileId by viewModel.defaultProfileId.collectAsState()
    val knockStates by viewModel.knockStates.collectAsState()
    val scope = rememberCoroutineScope()

    // State for Prompt IP dialog
    var ipPromptProfile by remember { mutableStateOf<SpaProfile?>(null) }
    var ipPromptValue by remember { mutableStateOf("") }
    var ipPromptContinuation by remember { mutableStateOf<((String?) -> Unit)?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = NeonCyan,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "SPA Client",
                            color = TextPrimaryDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onScanQr) {
                        Icon(
                            imageVector = Icons.Default.QrCodeScanner,
                            contentDescription = "Scan QR",
                            tint = NeonCyan
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DeepSpaceBlack,
                    titleContentColor = TextPrimaryDark
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddProfile,
                containerColor = NeonCyan,
                contentColor = DeepSpaceBlack,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Profile")
            }
        },
        containerColor = DeepSpaceBlack
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(DeepSpaceBlack, Color(0xFF0F141D))
                    )
                )
        ) {
            if (profiles.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = null,
                            tint = TextSecondaryDark,
                            modifier = Modifier.size(64.dp)
                        )
                        Text(
                            text = "No SPA Profiles Defined",
                            color = TextPrimaryDark,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Add a profile manually using the '+' button or scan an fwknop QR code setup.",
                            color = TextSecondaryDark,
                            fontSize = 14.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally),
                            lineHeight = 20.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 80.dp)
                ) {
                    items(profiles, key = { it.id }) { profile ->
                        val isDefault = profile.id == defaultProfileId
                        ProfileCard(
                            profile = profile,
                            isDefault = isDefault,
                            onCardClick = {
                                viewModel.triggerKnock(profile) {
                                    // Callback provider for Prompt IP
                                    ipPromptProfile = profile
                                    ipPromptValue = "0.0.0.0"
                                    kotlin.coroutines.suspendCoroutine { cont ->
                                        ipPromptContinuation = { resultIp ->
                                            cont.resumeWith(Result.success(resultIp))
                                        }
                                    }
                                }
                            },
                            onSetDefault = {
                                viewModel.setDefaultProfile(if (isDefault) null else profile.id)
                            },
                            onEdit = { onEditProfile(profile.id) },
                            onDelete = { viewModel.deleteProfile(profile.id) }
                        )
                    }
                }
            }

            // Knocking Status Dialog Overlays
            knockStates.forEach { (profileId, state) ->
                val profileName = profiles.firstOrNull { it.id == profileId }?.name ?: "Server"
                if (state !is KnockState.Idle) {
                    KnockStatusOverlay(
                        profileName = profileName,
                        state = state,
                        onDismiss = { viewModel.clearKnockState(profileId) }
                    )
                }
            }

            // Prompt IP Input Dialog
            ipPromptProfile?.let { profile ->
                Dialog(onDismissRequest = {
                    ipPromptContinuation?.invoke(null)
                    ipPromptProfile = null
                    ipPromptContinuation = null
                }) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DarkGlassBlue),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier.padding(16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Enter Access IP",
                                color = TextPrimaryDark,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Target: ${profile.name}\nSpecify the IP address that the server should open its firewall to allow connections from.",
                                color = TextSecondaryDark,
                                fontSize = 14.sp,
                                lineHeight = 18.sp
                            )
                            OutlinedTextField(
                                value = ipPromptValue,
                                onValueChange = { ipPromptValue = it },
                                label = { Text("Client External IP") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GrayBorder,
                                    focusedLabelColor = NeonCyan,
                                    unfocusedLabelColor = TextSecondaryDark
                                )
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        ipPromptValue = "0.0.0.0"
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = GrayBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Use 0.0.0.0", color = TextPrimaryDark, fontSize = 12.sp)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        ipPromptContinuation?.invoke(null)
                                        ipPromptProfile = null
                                        ipPromptContinuation = null
                                    }
                                ) {
                                    Text("Cancel", color = TextSecondaryDark)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        ipPromptContinuation?.invoke(ipPromptValue)
                                        ipPromptProfile = null
                                        ipPromptContinuation = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan)
                                ) {
                                    Text("Knock", color = DeepSpaceBlack)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProfileCard(
    profile: SpaProfile,
    isDefault: Boolean,
    onCardClick: () -> Unit,
    onSetDefault: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCardClick() },
        colors = CardDefaults.cardColors(containerColor = DarkGlassBlue),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = profile.name,
                        color = TextPrimaryDark,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${profile.protocol} // ${profile.serverIp}:${profile.serverPort}",
                        color = NeonCyan,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                IconButton(onClick = onSetDefault) {
                    Icon(
                        imageVector = if (isDefault) Icons.Default.Star else Icons.Default.StarBorder,
                        contentDescription = "Set Default",
                        tint = if (isDefault) NeonCyan else TextSecondaryDark
                    )
                }
            }

            Divider(color = GrayBorder, thickness = 1.dp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Access: ${if (profile.serverCmd.isNotBlank()) "Cmd: " + profile.serverCmd else profile.accessRequest}",
                        color = TextSecondaryDark,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "IP Mode: ${profile.sourceIpMode}",
                        color = TextSecondaryDark,
                        fontSize = 12.sp
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit",
                            tint = TextSecondaryDark
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Delete",
                            tint = NeonRed
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun KnockStatusOverlay(
    profileName: String,
    state: KnockState,
    onDismiss: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rotation")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Dialog(onDismissRequest = {
        if (state is KnockState.Success || state is KnockState.Error) {
            onDismiss()
        }
    }) {
        Card(
            colors = CardDefaults.cardColors(containerColor = DarkGlassBlue),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .width(280.dp)
                .padding(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = profileName,
                    color = TextPrimaryDark,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )

                Box(
                    modifier = Modifier.size(80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    when (state) {
                        is KnockState.ResolvingIp -> {
                            CircularProgressIndicator(
                                progress = 0.7f,
                                strokeWidth = 6.dp,
                                color = NeonCyan,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .rotate(angle)
                            )
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = NeonCyan,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        is KnockState.SendingPacket -> {
                            CircularProgressIndicator(
                                strokeWidth = 6.dp,
                                color = ElectricBlue,
                                modifier = Modifier.fillMaxSize()
                            )
                            Icon(
                                imageVector = Icons.Default.WifiTethering,
                                contentDescription = null,
                                tint = ElectricBlue,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        is KnockState.Success -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(40.dp))
                                    .background(NeonGreen.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Success",
                                    tint = NeonGreen,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                        is KnockState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(40.dp))
                                    .background(NeonRed.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Error",
                                    tint = NeonRed,
                                    modifier = Modifier.size(48.dp)
                                )
                            }
                        }
                        else -> {}
                    }
                }

                Text(
                    text = when (state) {
                        is KnockState.ResolvingIp -> "Resolving Client IP..."
                        is KnockState.SendingPacket -> "Transmitting SPA Knock..."
                        is KnockState.Success -> "Access Authorized"
                        is KnockState.Error -> "Authorization Failed"
                        else -> ""
                    },
                    color = TextPrimaryDark,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                )

                if (state is KnockState.Error) {
                    Text(
                        text = state.error,
                        color = TextSecondaryDark,
                        fontSize = 12.sp,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }

                if (state is KnockState.Success || state is KnockState.Error) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (state is KnockState.Success) NeonGreen else NeonRed,
                            contentColor = DeepSpaceBlack
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Dismiss", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
