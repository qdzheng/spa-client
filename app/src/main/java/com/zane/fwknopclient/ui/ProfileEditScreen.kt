package com.zane.fwknopclient.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zane.fwknopclient.model.SpaProfile
import com.zane.fwknopclient.ui.theme.*
import com.zane.fwknopclient.ui.viewmodel.ProfileViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileEditScreen(
    viewModel: ProfileViewModel,
    profileId: String?,
    onNavigateBack: () -> Unit
) {
    val profiles by viewModel.profiles.collectAsState()
    val isEditMode = !profileId.isNullOrBlank()

    // Find profile or create a default one
    val profileToEdit = remember(profileId, profiles) {
        profiles.firstOrNull { it.id == profileId } ?: SpaProfile(id = "")
    }

    // Input States
    var name by remember { mutableStateOf(profileToEdit.name) }
    var serverIp by remember { mutableStateOf(profileToEdit.serverIp) }
    var serverPort by remember { mutableStateOf(profileToEdit.serverPort.toString()) }
    var protocol by remember { mutableStateOf(profileToEdit.protocol) }
    var accessRequest by remember { mutableStateOf(profileToEdit.accessRequest) }
    var encryptionKey by remember { mutableStateOf(profileToEdit.encryptionKey) }
    var isKeyBase64 by remember { mutableStateOf(profileToEdit.isKeyBase64) }
    var hmacKey by remember { mutableStateOf(profileToEdit.hmacKey) }
    var isHmacBase64 by remember { mutableStateOf(profileToEdit.isHmacBase64) }
    var timeout by remember { mutableStateOf(profileToEdit.timeout.toString()) }
    var digestType by remember { mutableStateOf(profileToEdit.digestType) }
    var hmacType by remember { mutableStateOf(profileToEdit.hmacType) }
    var sourceIpMode by remember { mutableStateOf(profileToEdit.sourceIpMode) }
    var customSourceIp by remember { mutableStateOf(profileToEdit.customSourceIp) }
    var natAccess by remember { mutableStateOf(profileToEdit.natAccess) }
    var isNatLocal by remember { mutableStateOf(profileToEdit.isNatLocal) }
    var serverCmd by remember { mutableStateOf(profileToEdit.serverCmd) }
    var isLegacy by remember { mutableStateOf(profileToEdit.isLegacy) }

    // Access mode vs Cmd Mode Selection
    var isCommandMode by remember { mutableStateOf(profileToEdit.serverCmd.isNotBlank()) }

    var lastLoadedProfileId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(profileToEdit) {
        if (profileToEdit.id != lastLoadedProfileId) {
            name = profileToEdit.name
            serverIp = profileToEdit.serverIp
            serverPort = profileToEdit.serverPort.toString()
            protocol = profileToEdit.protocol
            accessRequest = profileToEdit.accessRequest
            encryptionKey = profileToEdit.encryptionKey
            isKeyBase64 = profileToEdit.isKeyBase64
            hmacKey = profileToEdit.hmacKey
            isHmacBase64 = profileToEdit.isHmacBase64
            timeout = profileToEdit.timeout.toString()
            digestType = profileToEdit.digestType
            hmacType = profileToEdit.hmacType
            sourceIpMode = profileToEdit.sourceIpMode
            customSourceIp = profileToEdit.customSourceIp
            natAccess = profileToEdit.natAccess
            isNatLocal = profileToEdit.isNatLocal
            serverCmd = profileToEdit.serverCmd
            isLegacy = profileToEdit.isLegacy
            isCommandMode = profileToEdit.serverCmd.isNotBlank()
            lastLoadedProfileId = profileToEdit.id
        }
    }

    // UI flags
    var passwordVisible by remember { mutableStateOf(false) }
    var hmacVisible by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showAdvanced by remember { mutableStateOf(false) }

    // Dropdown expanded flags
    var protocolExpanded by remember { mutableStateOf(false) }
    var sourceIpExpanded by remember { mutableStateOf(false) }
    var digestExpanded by remember { mutableStateOf(false) }
    var hmacTypeExpanded by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditMode) "Edit Profile" else "Add Profile",
                        fontWeight = FontWeight.Bold,
                        color = TextPrimaryDark
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = NeonCyan
                        )
                    }
                },
                actions = {
                    IconButton(onClick = {
                        val profile = SpaProfile(
                            id = if (profileToEdit.id.isBlank()) java.util.UUID.randomUUID().toString() else profileToEdit.id,
                            name = name,
                            serverIp = serverIp,
                            serverPort = serverPort.toIntOrNull() ?: 62201,
                            protocol = protocol,
                            accessRequest = if (isCommandMode) "" else accessRequest,
                            encryptionKey = encryptionKey,
                            isKeyBase64 = isKeyBase64,
                            hmacKey = hmacKey,
                            isHmacBase64 = isHmacBase64,
                            timeout = timeout.toIntOrNull() ?: 30,
                            digestType = digestType,
                            hmacType = hmacType,
                            sourceIpMode = sourceIpMode,
                            customSourceIp = customSourceIp,
                            natAccess = natAccess,
                            isNatLocal = isNatLocal,
                            serverCmd = if (isCommandMode) serverCmd else "",
                            isLegacy = isLegacy
                        )
                        val err = profile.isValid()
                        if (err != null) {
                            validationError = err
                        } else {
                            viewModel.saveProfile(profile)
                            onNavigateBack()
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = "Save",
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
        containerColor = DeepSpaceBlack
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(DeepSpaceBlack, Color(0xFF0F141D))
                    )
                )
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            validationError?.let {
                Card(
                    colors = CardDefaults.cardColors(containerColor = NeonRed.copy(alpha = 0.15f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Error, contentDescription = null, tint = NeonRed)
                        Text(text = it, color = TextPrimaryDark, fontSize = 14.sp)
                    }
                }
            }

            // --- Section 1: Basic Info ---
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkGlassBlue),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "General Settings",
                        color = NeonCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Profile Name") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GrayBorder,
                            focusedLabelColor = NeonCyan,
                            unfocusedLabelColor = TextSecondaryDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = serverIp,
                        onValueChange = { serverIp = it },
                        label = { Text("Server Host / IP Address") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GrayBorder,
                            focusedLabelColor = NeonCyan,
                            unfocusedLabelColor = TextSecondaryDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = serverPort,
                            onValueChange = { serverPort = it },
                            label = { Text("Port") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GrayBorder,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondaryDark
                            ),
                            modifier = Modifier.weight(1f)
                        )

                        // Protocol Selector
                        ExposedDropdownMenuBox(
                            expanded = protocolExpanded,
                            onExpandedChange = { protocolExpanded = !protocolExpanded },
                            modifier = Modifier.weight(1.5f)
                        ) {
                            OutlinedTextField(
                                readOnly = true,
                                value = protocol,
                                onValueChange = {},
                                label = { Text("Protocol") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = protocolExpanded) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GrayBorder,
                                    focusedLabelColor = NeonCyan,
                                    unfocusedLabelColor = TextSecondaryDark
                                ),
                                modifier = Modifier.menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = protocolExpanded,
                                onDismissRequest = { protocolExpanded = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("UDP") },
                                    onClick = { protocol = "UDP"; protocolExpanded = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("TCP") },
                                    onClick = { protocol = "TCP"; protocolExpanded = false }
                                )
                                DropdownMenuItem(
                                    text = { Text("HTTP") },
                                    onClick = { protocol = "HTTP"; protocolExpanded = false }
                                )
                            }
                        }
                    }
                }
            }

            // --- Section 2: Knocking Target & Mode ---
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkGlassBlue),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Knock Configuration",
                        color = NeonCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "Command Mode", color = TextPrimaryDark, modifier = Modifier.weight(1f))
                        Switch(
                            checked = isCommandMode,
                            onCheckedChange = { isCommandMode = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeonCyan,
                                checkedTrackColor = NeonCyan.copy(alpha = 0.5f)
                            )
                        )
                    }

                    if (!isCommandMode) {
                        OutlinedTextField(
                            value = accessRequest,
                            onValueChange = { accessRequest = it },
                            label = { Text("Access Request String") },
                            placeholder = { Text("tcp/22") },
                            supportingText = { Text("e.g. tcp/22 or udp/48533. Do NOT prefix with client/allow IP.", fontSize = 11.sp, color = TextSecondaryDark) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GrayBorder,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondaryDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = timeout,
                            onValueChange = { timeout = it },
                            label = { Text("Access Timeout (seconds)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GrayBorder,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondaryDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        OutlinedTextField(
                            value = serverCmd,
                            onValueChange = { serverCmd = it },
                            label = { Text("Server Shell Command") },
                            placeholder = { Text("touch /tmp/knocked") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GrayBorder,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondaryDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Source IP Mode selection
                    ExposedDropdownMenuBox(
                        expanded = sourceIpExpanded,
                        onExpandedChange = { sourceIpExpanded = !sourceIpExpanded }
                    ) {
                        OutlinedTextField(
                            readOnly = true,
                            value = sourceIpMode,
                            onValueChange = {},
                            label = { Text("Client IP Mode") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sourceIpExpanded) },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GrayBorder,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondaryDark
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .menuAnchor()
                        )
                        ExposedDropdownMenu(
                            expanded = sourceIpExpanded,
                            onDismissRequest = { sourceIpExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Resolve IP (Fetch external WAN IP)") },
                                onClick = { sourceIpMode = "Resolve IP"; sourceIpExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("0.0.0.0 (Wildcard IP)") },
                                onClick = { sourceIpMode = "0.0.0.0"; sourceIpExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Prompt (Input custom IP on click)") },
                                onClick = { sourceIpMode = "Prompt"; sourceIpExpanded = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Custom (Fixed user IP)") },
                                onClick = { sourceIpMode = "Custom"; sourceIpExpanded = false }
                            )
                        }
                    }

                    if (sourceIpMode == "Custom") {
                        OutlinedTextField(
                            value = customSourceIp,
                            onValueChange = { customSourceIp = it },
                            label = { Text("Fixed Client IP") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GrayBorder,
                                    focusedLabelColor = NeonCyan,
                                    unfocusedLabelColor = TextSecondaryDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // --- Section 3: Keys ---
            Card(
                colors = CardDefaults.cardColors(containerColor = DarkGlassBlue),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Security Keys",
                        color = NeonCyan,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = encryptionKey,
                        onValueChange = { encryptionKey = it },
                        label = { Text("Encryption Key (Rijndael)") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = TextSecondaryDark
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GrayBorder,
                            focusedLabelColor = NeonCyan,
                            unfocusedLabelColor = TextSecondaryDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Key is Base64 Encoded",
                            color = TextPrimaryDark,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = isKeyBase64,
                            onCheckedChange = { isKeyBase64 = it },
                            colors = CheckboxDefaults.colors(checkedColor = NeonCyan)
                        )
                    }

                    Divider(color = GrayBorder, thickness = 1.dp, modifier = Modifier.padding(vertical = 4.dp))

                    OutlinedTextField(
                        value = hmacKey,
                        onValueChange = { hmacKey = it },
                        label = { Text("HMAC Key (Optional but recommended)") },
                        singleLine = true,
                        visualTransformation = if (hmacVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { hmacVisible = !hmacVisible }) {
                                Icon(
                                    imageVector = if (hmacVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                    contentDescription = null,
                                    tint = TextSecondaryDark
                                )
                            }
                        },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonCyan,
                            unfocusedBorderColor = GrayBorder,
                            focusedLabelColor = NeonCyan,
                            unfocusedLabelColor = TextSecondaryDark
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "HMAC Key is Base64 Encoded",
                            color = TextPrimaryDark,
                            fontSize = 14.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Checkbox(
                            checked = isHmacBase64,
                            onCheckedChange = { isHmacBase64 = it },
                            colors = CheckboxDefaults.colors(checkedColor = NeonCyan)
                        )
                    }
                }
            }

            // --- Section 4: Advanced ---
            Button(
                onClick = { showAdvanced = !showAdvanced },
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                contentPadding = PaddingValues(0.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (showAdvanced) "Hide Advanced Settings" else "Show Advanced Settings",
                        color = NeonCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Icon(
                        imageVector = if (showAdvanced) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = NeonCyan
                    )
                }
            }

            if (showAdvanced) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = DarkGlassBlue),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Digest Selector
                        ExposedDropdownMenuBox(
                            expanded = digestExpanded,
                            onExpandedChange = { digestExpanded = !digestExpanded }
                        ) {
                            OutlinedTextField(
                                readOnly = true,
                                value = digestType,
                                onValueChange = {},
                                label = { Text("Digest Algorithm") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = digestExpanded) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GrayBorder,
                                    focusedLabelColor = NeonCyan,
                                    unfocusedLabelColor = TextSecondaryDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = digestExpanded,
                                onDismissRequest = { digestExpanded = false }
                            ) {
                                listOf("SHA256", "SHA384", "SHA512", "MD5", "SHA1").forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type) },
                                        onClick = { digestType = type; digestExpanded = false }
                                    )
                                }
                            }
                        }

                        // HMAC Digest Type Selector
                        ExposedDropdownMenuBox(
                            expanded = hmacTypeExpanded,
                            onExpandedChange = { hmacTypeExpanded = !hmacTypeExpanded }
                        ) {
                            OutlinedTextField(
                                readOnly = true,
                                value = hmacType,
                                onValueChange = {},
                                label = { Text("HMAC Authentication Type") },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = hmacTypeExpanded) },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = NeonCyan,
                                    unfocusedBorderColor = GrayBorder,
                                    focusedLabelColor = NeonCyan,
                                    unfocusedLabelColor = TextSecondaryDark
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor()
                            )
                            ExposedDropdownMenu(
                                expanded = hmacTypeExpanded,
                                onDismissRequest = { hmacTypeExpanded = false }
                            ) {
                                listOf("SHA256", "SHA384", "SHA512", "MD5", "SHA1").forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type) },
                                        onClick = { hmacType = type; hmacTypeExpanded = false }
                                    )
                                }
                            }
                        }

                        // NAT string
                        OutlinedTextField(
                            value = natAccess,
                            onValueChange = { natAccess = it },
                            label = { Text("NAT Access Request") },
                            placeholder = { Text("192.168.1.5,22") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = NeonCyan,
                                unfocusedBorderColor = GrayBorder,
                                focusedLabelColor = NeonCyan,
                                unfocusedLabelColor = TextSecondaryDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Is NAT Local?",
                                color = TextPrimaryDark,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = isNatLocal,
                                onCheckedChange = { isNatLocal = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NeonCyan,
                                    checkedTrackColor = NeonCyan.copy(alpha = 0.5f)
                                )
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Use Legacy Crypt Mode (pre-2.5 IV)",
                                color = TextPrimaryDark,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = isLegacy,
                                onCheckedChange = { isLegacy = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = NeonCyan,
                                    checkedTrackColor = NeonCyan.copy(alpha = 0.5f)
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(30.dp))
        }
    }
}
