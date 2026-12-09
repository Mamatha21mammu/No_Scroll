package com.mamatha.noscrollai

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.delay
import java.util.*

data class FocusTask(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val startHour: Int = 9,
    val startMinute: Int = 0,
    val endHour: Int = 10,
    val endMinute: Int = 0,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val category: TaskCategory = TaskCategory.WORK,
    val isActive: Boolean = false,
    val isCompleted: Boolean = false,
    val progress: Float = 0f,
    val timeSpent: Long = 0L,
    val createdDate: Long = System.currentTimeMillis(),
    val focusStartTime: Long = 0L
)

enum class TaskPriority(val color: Color, val label: String) {
    LOW(Color(0xFF4CAF50), "Low"),
    MEDIUM(Color(0xFFFF9800), "Medium"),
    HIGH(Color(0xFFF44336), "High"),
    URGENT(Color(0xFF9C27B0), "Urgent")
}

enum class TaskCategory(val icon: ImageVector, val color: Color, val label: String) {
    WORK(Icons.Filled.Work, Color(0xFF2196F3), "Work"),
    STUDY(Icons.Filled.School, Color(0xFF4CAF50), "Study"),
    PERSONAL(Icons.Filled.Person, Color(0xFFFF9800), "Personal"),
    FITNESS(Icons.Filled.FitnessCenter, Color(0xFFE91E63), "Fitness"),
    CREATIVE(Icons.Filled.Brush, Color(0xFF9C27B0), "Creative")
}

@Composable
fun PremiumTaskScreen(
    onLogout: () -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val sharedPref = context.getSharedPreferences("NoScrollAI_Tasks", Context.MODE_PRIVATE)

    var tasks by remember { mutableStateOf(loadTasksFromStorage(sharedPref)) }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFilter by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showPermissionDialog by remember { mutableStateOf(false) }
    var hasAccessibilityPermission by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember { mutableStateOf(true) }
    var hasUsageStatsPermission by remember { mutableStateOf(false) }

    // Request notification permission for Android 13+
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
    }

    // Function to check all permissions
    fun checkAllPermissions() {
        hasAccessibilityPermission = isAccessibilityServiceEnabled(context)
        hasUsageStatsPermission = hasUsageStatsPermission(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            hasNotificationPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    // Check permissions on lifecycle resume (when user returns from settings)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                checkAllPermissions()
                // Auto-dismiss permission dialog if all permissions are granted
                if (hasAccessibilityPermission && hasUsageStatsPermission && hasNotificationPermission) {
                    showPermissionDialog = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Initial permission check
    LaunchedEffect(Unit) {
        checkAllPermissions()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Show permission dialog if any permission is missing
    LaunchedEffect(hasAccessibilityPermission, hasUsageStatsPermission, hasNotificationPermission) {
        if (!hasAccessibilityPermission || !hasUsageStatsPermission || !hasNotificationPermission) {
            showPermissionDialog = true
        }
    }

    // Animated background
    val infiniteTransition = rememberInfiniteTransition(label = "background")
    val animatedGradient by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ), label = "gradient"
    )

    val backgroundBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFF667eea).copy(alpha = 0.1f + animatedGradient * 0.1f),
            Color(0xFF764ba2).copy(alpha = 0.1f + animatedGradient * 0.1f),
            Color(0xFFf093fb).copy(alpha = 0.1f + animatedGradient * 0.1f)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp)
        ) {
            // Header with logo and slogan
            PremiumHeader(
                onLogout = onLogout,
                totalTasks = tasks.size,
                completedTasks = tasks.count { it.isCompleted },
                activeTasks = tasks.count { it.isActive }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Stats Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard(
                    title = "Today's Focus",
                    value = formatTime(tasks.filter { it.isActive }.sumOf { it.timeSpent }),
                    icon = Icons.Filled.Timer,
                    color = Color(0xFF4CAF50),
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    title = "Avg. Session",
                    value = "${(tasks.map { it.progress }.average() * 100).toInt()}%",
                    icon = Icons.Filled.TrendingUp,
                    color = Color(0xFF2196F3),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Search and Filter Bar
            SearchAndFilterBar(
                searchQuery = searchQuery,
                onSearchChange = { searchQuery = it },
                selectedFilter = selectedFilter,
                onFilterChange = { selectedFilter = it }
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Task List
            AnimatedTaskList(
                tasks = tasks.filter { task ->
                    val matchesSearch = searchQuery.isEmpty() ||
                            task.title.contains(searchQuery, ignoreCase = true) ||
                            task.description.contains(searchQuery, ignoreCase = true)
                    val matchesFilter = selectedFilter == "All" ||
                            task.category.label == selectedFilter ||
                            (selectedFilter == "Active" && task.isActive) ||
                            (selectedFilter == "Completed" && task.isCompleted)
                    matchesSearch && matchesFilter
                },
                onTaskUpdate = { updatedTask ->
                    tasks = tasks.map { if (it.id == updatedTask.id) updatedTask else it }
                    saveTasksToStorage(sharedPref, tasks)

                    // Start/stop monitoring service based on task state
                    if (updatedTask.isActive) {
                        startMonitoringService(context, updatedTask)
                    } else {
                        stopMonitoringService(context)
                    }
                },
                onTaskDelete = { taskId ->
                    tasks = tasks.filter { it.id != taskId }
                    saveTasksToStorage(sharedPref, tasks)
                },
                context = context
            )
        }

        // Floating Action Button
        FloatingActionButton(
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp),
            containerColor = Color(0xFF667eea)
        ) {
            Icon(Icons.Filled.Add, contentDescription = "Add Task", tint = Color.White)
        }
    }

    // Add Task Dialog
    if (showAddDialog) {
        AddTaskDialog(
            onDismiss = { showAddDialog = false },
            onAddTask = { task ->
                tasks = tasks + task
                saveTasksToStorage(sharedPref, tasks)
                showAddDialog = false
            }
        )
    }

    // Permission Dialog - Updated with better permission checking
    if (showPermissionDialog) {
        PermissionDialog(
            hasAccessibilityPermission = hasAccessibilityPermission,
            hasUsageStatsPermission = hasUsageStatsPermission,
            hasNotificationPermission = hasNotificationPermission,
            onDismiss = { showPermissionDialog = false },
            onGrantAccessibility = {
                val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                context.startActivity(intent)
            },
            onGrantUsageStats = {
                val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                context.startActivity(intent)
            }
        )
    }
}

@Composable
fun PremiumHeader(
    onLogout: () -> Unit,
    totalTasks: Int,
    completedTasks: Int,
    activeTasks: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "NoScroll",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFFFF5E1)

            )
            Text(
                text = "Stop the Scroll, Start the Goal",
                fontSize = 14.sp,
                color = Color(0xFF718096)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Quick stats
            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "$activeTasks active",
                    fontSize = 12.sp,
                    color = Color(0xFF4CAF50),
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "$completedTasks done",
                    fontSize = 12.sp,
                    color = Color(0xFF666666)
                )
            }

            IconButton(
                onClick = onLogout,
                modifier = Modifier
                    .size(48.dp)
                    .background(Color.White, CircleShape)
            ) {
                Icon(Icons.Filled.ExitToApp, contentDescription = "Logout", tint = Color(0xFF667eea))
            }
        }
    }
}

@Composable
fun StatCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF2D3748)
            )
            Text(
                text = title,
                fontSize = 12.sp,
                color = Color(0xFF718096)
            )
        }
    }
}

@Composable
fun SearchAndFilterBar(
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    selectedFilter: String,
    onFilterChange: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Search Field
            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search tasks...") },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = "Search")
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF667eea),
                    cursorColor = Color(0xFF667eea)
                )
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf("All", "Active", "Completed", "Work", "Study", "Personal")
                items(filters) { filter ->
                    FilterChip(
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter) },
                        selected = selectedFilter == filter,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF667eea),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun AnimatedTaskList(
    tasks: List<FocusTask>,
    onTaskUpdate: (FocusTask) -> Unit,
    onTaskDelete: (String) -> Unit,
    context: Context
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(tasks, key = { it.id }) { task ->
            TaskCard(
                task = task,
                onTaskUpdate = onTaskUpdate,
                onTaskDelete = onTaskDelete,
                context = context
            )
        }
    }
}

@Composable
fun TaskCard(
    task: FocusTask,
    onTaskUpdate: (FocusTask) -> Unit,
    onTaskDelete: (String) -> Unit,
    context: Context
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        task.category.icon,
                        contentDescription = null,
                        tint = task.category.color,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = task.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2D3748)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Priority Badge
                    Card(
                        colors = CardDefaults.cardColors(containerColor = task.priority.color),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = task.priority.label,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 10.sp,
                            color = Color.White,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Status Badge
                    if (task.isActive) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF4CAF50))
                        ) {
                            Text(
                                text = "ACTIVE",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                fontSize = 10.sp,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            if (task.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = task.description,
                    fontSize = 14.sp,
                    color = Color(0xFF718096),
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Time and Progress Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Filled.Schedule,
                        contentDescription = null,
                        tint = Color(0xFF667eea),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${String.format("%02d:%02d", task.startHour, task.startMinute)} - ${String.format("%02d:%02d", task.endHour, task.endMinute)}",
                        fontSize = 14.sp,
                        color = Color(0xFF667eea),
                        fontWeight = FontWeight.Medium
                    )
                }

                Text(
                    text = "${(task.progress * 100).toInt()}% Complete",
                    fontSize = 12.sp,
                    color = Color(0xFF718096)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Bar
            LinearProgressIndicator(
                progress = { task.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp),
                color = Color(0xFF667eea),
                trackColor = Color(0xFFE2E8F0),
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Start/Stop Button
                Button(
                    onClick = {
                        val updatedTask = task.copy(
                            isActive = !task.isActive,
                            focusStartTime = if (!task.isActive) System.currentTimeMillis() else 0L
                        )
                        onTaskUpdate(updatedTask)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (task.isActive) Color(0xFFF44336) else Color(0xFF4CAF50)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (task.isActive) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (task.isActive) "Stop" else "Start",
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Complete Button
                OutlinedButton(
                    onClick = {
                        onTaskUpdate(task.copy(isCompleted = !task.isCompleted, progress = if (!task.isCompleted) 1f else 0f))
                    },
                    border = BorderStroke(1.dp, Color(0xFF667eea)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            if (task.isCompleted) Icons.Filled.Undo else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF667eea),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            if (task.isCompleted) "Undo" else "Done",
                            color = Color(0xFF667eea),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Delete Button
                IconButton(
                    onClick = { onTaskDelete(task.id) }
                ) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete",
                        tint = Color(0xFFF44336)
                    )
                }
            }
        }
    }
}

@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onAddTask: (FocusTask) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(TaskCategory.WORK) }
    var selectedPriority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var startHour by remember { mutableIntStateOf(9) }
    var startMinute by remember { mutableIntStateOf(0) }
    var endHour by remember { mutableIntStateOf(10) }
    var endMinute by remember { mutableIntStateOf(0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Create New Task",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Task Title") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (Optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )

                // Category Selection
                Text("Category", fontWeight = FontWeight.Medium)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TaskCategory.values()) { category ->
                        FilterChip(
                            onClick = { selectedCategory = category },
                            label = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        category.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(category.label)
                                }
                            },
                            selected = selectedCategory == category,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = category.color,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Priority Selection
                Text("Priority", fontWeight = FontWeight.Medium)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(TaskPriority.values()) { priority ->
                        FilterChip(
                            onClick = { selectedPriority = priority },
                            label = { Text(priority.label) },
                            selected = selectedPriority == priority,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = priority.color,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                // Focus Time
                Text("Focus Time", fontWeight = FontWeight.Medium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Start", fontSize = 12.sp, color = Color(0xFF718096))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${String.format("%02d", startHour)}:${String.format("%02d", startMinute)}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { if (startHour > 0) startHour-- }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease hour")
                            }
                            IconButton(onClick = { if (startHour < 23) startHour++ }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase hour")
                            }
                        }
                    }

                    Icon(Icons.Filled.ArrowForward, contentDescription = "to")

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("End", fontSize = 12.sp, color = Color(0xFF718096))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${String.format("%02d", endHour)}:${String.format("%02d", endMinute)}",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            IconButton(onClick = { if (endHour > 0) endHour-- }) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease hour")
                            }
                            IconButton(onClick = { if (endHour < 23) endHour++ }) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase hour")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onAddTask(
                            FocusTask(
                                title = title,
                                description = description,
                                category = selectedCategory,
                                priority = selectedPriority,
                                startHour = startHour,
                                startMinute = startMinute,
                                endHour = endHour,
                                endMinute = endMinute
                            )
                        )
                    }
                },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF667eea))
            ) {
                Text("Create Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color(0xFF718096))
            }
        }
    )
}

@Composable
fun PermissionDialog(
    hasAccessibilityPermission: Boolean,
    hasUsageStatsPermission: Boolean,
    hasNotificationPermission: Boolean,
    onDismiss: () -> Unit,
    onGrantAccessibility: () -> Unit,
    onGrantUsageStats: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Permissions Required",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text("NoScroll AI needs the following permissions to help you stay focused:")
                Spacer(modifier = Modifier.height(12.dp))

                PermissionItem(
                    text = "Usage Access - To monitor app usage during focus sessions",
                    isGranted = hasUsageStatsPermission
                )
                PermissionItem(
                    text = "Accessibility Service - To detect when you switch to distracting apps",
                    isGranted = hasAccessibilityPermission
                )
                PermissionItem(
                    text = "Notifications - To send focus reminders and alerts",
                    isGranted = hasNotificationPermission
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text("These permissions are only used to help you maintain focus during your scheduled tasks.")
            }
        },
        confirmButton = {
            Column {
                if (!hasUsageStatsPermission) {
                    Button(
                        onClick = onGrantUsageStats,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF667eea))
                    ) {
                        Text("Grant Usage Access")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (!hasAccessibilityPermission) {
                    Button(
                        onClick = onGrantAccessibility,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF667eea))
                    ) {
                        Text("Grant Accessibility")
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }

                if (hasAccessibilityPermission && hasUsageStatsPermission && hasNotificationPermission) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                    ) {
                        Text("All Set! Continue")
                    }
                }
            }
        },
        dismissButton = {
            if (!hasAccessibilityPermission || !hasUsageStatsPermission) {
                TextButton(onClick = onDismiss) {
                    Text("Maybe Later", color = Color(0xFF718096))
                }
            }
        }
    )
}

@Composable
fun PermissionItem(
    text: String,
    isGranted: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            if (isGranted) Icons.Filled.CheckCircle else Icons.Filled.Circle,
            contentDescription = null,
            tint = if (isGranted) Color(0xFF4CAF50) else Color(0xFF718096),
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = text,
            fontSize = 14.sp,
            color = if (isGranted) Color(0xFF4CAF50) else Color(0xFF2D3748)
        )
    }
}

// Helper functions
fun isAccessibilityServiceEnabled(context: Context): Boolean {
    return try {
        val accessibilityManager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val enabledServices = accessibilityManager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        enabledServices.any { service ->
            service.resolveInfo.serviceInfo.packageName == context.packageName
        }
    } catch (e: Exception) {
        false
    }
}

fun hasUsageStatsPermission(context: Context): Boolean {
    return try {
        val usageStatsManager = context.getSystemService(Context.USAGE_STATS_SERVICE) as android.app.usage.UsageStatsManager
        val currentTime = System.currentTimeMillis()
        val stats = usageStatsManager.queryUsageStats(
            android.app.usage.UsageStatsManager.INTERVAL_DAILY,
            currentTime - 60000,
            currentTime
        )
        stats.isNotEmpty()
    } catch (e: Exception) {
        false
    }
}

fun saveTasksToStorage(sharedPref: SharedPreferences, tasks: List<FocusTask>) {
    val gson = Gson()
    val json = gson.toJson(tasks)
    with(sharedPref.edit()) {
        putString("tasks", json)
        apply()
    }
}

fun loadTasksFromStorage(sharedPref: SharedPreferences): List<FocusTask> {
    val gson = Gson()
    val json = sharedPref.getString("tasks", null)
    return if (json != null) {
        val type = object : TypeToken<List<FocusTask>>() {}.type
        gson.fromJson(json, type)
    } else {
        emptyList()
    }
}

fun formatTime(milliseconds: Long): String {
    val seconds = milliseconds / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    return when {
        hours > 0 -> "${hours}h ${minutes % 60}m"
        minutes > 0 -> "${minutes}m"
        else -> "${seconds}s"
    }
}

fun startMonitoringService(context: Context, task: FocusTask) {
    val intent = Intent(context, ReliableMonitoringService::class.java).apply {
        action = ReliableMonitoringService.ACTION_START_MONITORING
        putExtra("task_title", task.title)
        putExtra("start_hour", task.startHour)
        putExtra("start_minute", task.startMinute)
        putExtra("end_hour", task.endHour)
        putExtra("end_minute", task.endMinute)
    }

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        context.startForegroundService(intent)
    } else {
        context.startService(intent)
    }
}

fun stopMonitoringService(context: Context) {
    val intent = Intent(context, ReliableMonitoringService::class.java).apply {
        action = ReliableMonitoringService.ACTION_STOP_MONITORING
    }
    context.startService(intent)
}