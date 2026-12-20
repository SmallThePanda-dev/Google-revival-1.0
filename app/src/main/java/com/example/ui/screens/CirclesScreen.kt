package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.CircleGroup
import com.example.data.UiState
import com.example.ui.components.BeveledTopBar
import com.example.ui.components.CirclesTileIcon
import com.example.ui.components.GlossyBlueButton
import com.example.ui.components.SquareAvatar
import com.example.ui.theme.BevelBorder
import com.example.ui.theme.GPlusBlue
import com.example.ui.theme.GPlusBlueLabel
import com.example.ui.theme.GPlusGreen
import com.example.ui.theme.GPlusRed
import com.example.ui.theme.GPlusYellow
import com.example.ui.theme.HairlineDivider
import com.example.ui.theme.InkMuted
import com.example.ui.theme.InkOnDark
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.PureWhite
import com.example.ui.theme.SoftCanvas

private val CIRCLE_COLOR_OPTIONS = listOf(
    "#3B88F6" to GPlusBlue,
    "#DD4B39" to GPlusRed,
    "#5EA83A" to GPlusGreen,
    "#F4B400" to GPlusYellow,
    "#333333" to Color(0xFF333333)
)

@Composable
fun CirclesScreen(
    circlesState: UiState<List<CircleGroup>>,
    onBack: () -> Unit,
    onOpenCircleInStream: (String) -> Unit,
    onCreateCircle: (name: String, colorHex: String, description: String) -> Unit,
    onUpdateMembers: (circleId: String, members: List<String>) -> Unit,
    onDeleteCircle: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showCreateDialog by remember { mutableStateOf(false) }
    var managingCircle by remember { mutableStateOf<CircleGroup?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(SoftCanvas)
            .navigationBarsPadding()
    ) {
        BeveledTopBar(
            showBack = true,
            onBack = onBack,
            titleContent = {
                Text("Circles", style = MaterialTheme.typography.titleLarge, color = InkOnDark)
            },
            actions = {
                IconButton(
                    onClick = { showCreateDialog = true },
                    modifier = Modifier.testTag("create_circle_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Create circle", tint = InkOnDark)
                }
            }
        )

        when (circlesState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GPlusRed)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(circlesState.message, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
            }
            is UiState.Success -> {
                LazyColumn(
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, HairlineDivider),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(14.dp)
                            ) {
                                CirclesTileIcon(modifier = Modifier.size(64.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Organize your people",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Tap any circle to view its Stream, or add people directly into its ring.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary
                                    )
                                }
                            }
                        }
                    }

                    items(circlesState.data, key = { it.id }) { circle ->
                        val ringColor = parseColorSafe(circle.colorHex)
                        Surface(
                            color = PureWhite,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(1.dp, HairlineDivider),
                            shadowElevation = 1.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenCircleInStream(circle.id) }
                                .testTag("circle_card_${circle.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .border(5.dp, ringColor, CircleShape)
                                        .background(ringColor.copy(alpha = 0.08f))
                                ) {
                                    Text(
                                        text = "${circle.memberNames.size}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = ringColor
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = circle.name,
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = if (circle.memberNames.isEmpty()) {
                                            "No people yet"
                                        } else {
                                            circle.memberNames.take(4).joinToString(", ")
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 1
                                    )
                                }
                                IconButton(
                                    onClick = { managingCircle = circle },
                                    modifier = Modifier.testTag("manage_circle_${circle.id}")
                                ) {
                                    Icon(
                                        Icons.Default.PersonAdd,
                                        contentDescription = "Manage people in ${circle.name}",
                                        tint = GPlusBlueLabel
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteCircle(circle.id) }
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete ${circle.name}",
                                        tint = InkMuted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        var description by remember { mutableStateOf("") }
        var colorHex by remember { mutableStateOf("#3B88F6") }

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = PureWhite,
            title = { Text("Create new circle") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { if (it.length <= 40) name = it },
                        label = { Text("Circle name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("circle_name_input")
                    )
                    OutlinedTextField(
                        value = description,
                        onValueChange = { if (it.length <= 160) description = it },
                        label = { Text("Description (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Ring color", style = MaterialTheme.typography.labelMedium, color = InkSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CIRCLE_COLOR_OPTIONS.forEach { (hex, color) ->
                            Box(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (colorHex == hex) 3.dp else 1.dp,
                                        color = if (colorHex == hex) InkPrimary else BevelBorder,
                                        shape = CircleShape
                                    )
                                    .clickable { colorHex = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = {
                        onCreateCircle(name.trim(), colorHex, description.trim())
                        showCreateDialog = false
                    },
                    modifier = Modifier.testTag("confirm_create_circle")
                ) {
                    Text("Create", color = GPlusBlueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }

    managingCircle?.let { circle ->
        var newPerson by remember(circle.id) { mutableStateOf("") }
        val members = remember(circle.id) { mutableStateListOf<String>().apply { addAll(circle.memberNames) } }

        AlertDialog(
            onDismissRequest = { managingCircle = null },
            containerColor = PureWhite,
            title = { Text("People in ${circle.name}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPerson,
                            onValueChange = { newPerson = it },
                            label = { Text("Add name") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("circle_member_input")
                        )
                        Spacer(Modifier.width(6.dp))
                        GlossyBlueButton(
                            text = "Add",
                            enabled = newPerson.isNotBlank(),
                            onClick = {
                                val clean = newPerson.trim()
                                if (clean.isNotEmpty() && clean !in members && members.size < 50) {
                                    members.add(clean)
                                }
                                newPerson = ""
                            }
                        )
                    }
                    HorizontalDivider(color = SoftCanvas)
                    if (members.isEmpty()) {
                        Text("No people added yet.", style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    } else {
                        members.forEach { person ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                SquareAvatar(name = person, size = 28.dp)
                                Spacer(Modifier.width(8.dp))
                                Text(person, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                IconButton(onClick = { members.remove(person) }) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove $person", tint = GPlusRed, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateMembers(circle.id, members.toList())
                        managingCircle = null
                    }
                ) {
                    Text("Save", color = GPlusBlueLabel)
                }
            },
            dismissButton = {
                TextButton(onClick = { managingCircle = null }) {
                    Text("Cancel", color = InkSecondary)
                }
            }
        )
    }
}

private fun parseColorSafe(hex: String): Color = try {
    Color(android.graphics.Color.parseColor(hex))
} catch (_: Exception) {
    GPlusBlue
}
