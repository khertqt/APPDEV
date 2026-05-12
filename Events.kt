package com.example.qwert

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.net.Uri
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.ResultPoint
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.journeyapps.barcodescanner.BarcodeCallback
import com.journeyapps.barcodescanner.BarcodeResult
import com.journeyapps.barcodescanner.DecoratedBarcodeView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.EnumMap
import java.util.Locale

private val Primary = Color(0xFF2563EB)
private val Background = Color(0xFFF8FAFC)
private val SurfaceWhite = Color.White
private val TextDark = Color(0xFF0F172A)
private val TextMuted = Color(0xFF64748B)
private val Danger = Color(0xFFEF4444)
private val Success = Color(0xFF16A34A)

data class EventItem(
    val id: Int,
    val name: String,
    val date: String,
    val location: String? = "",
    val description: String
)

data class MemberItem(
    val id: Int,
    val firstName: String,
    val lastName: String,
    val birthdate: String? = "",
    val gender: String? = "",
    val address: String,
    val contact: String,
    val zone: String,
    val role: String
)

data class AttendanceItem(
    val eventId: Int,
    val memberId: Int,
    val timestamp: String
)

data class NavItem(
    val label: String,
    val icon: ImageVector
)

@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
fun SectionTitle(text: String) {
    Text(text = text, color = TextDark, fontSize = 18.sp)
}

@Composable
fun InfoLine(
    icon: ImageVector,
    text: String
) {
    if (text.isBlank()) return

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(14.dp)
        )

        Spacer(modifier = Modifier.width(7.dp))

        Text(
            text = text,
            color = TextDark.copy(alpha = 0.82f),
            fontSize = 13.sp
        )
    }
}

@Composable
fun ZoneBadge(zone: String) {
    Surface(
        color = Primary,
        shape = RoundedCornerShape(5.dp)
    ) {
        Text(
            text = zone,
            color = Color.White,
            fontSize = 10.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun SmallIconButton(
    icon: ImageVector,
    tint: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(32.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(19.dp)
        )
    }
}

@Composable
fun QrTextIcon(
    onClick: () -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.size(width = 38.dp, height = 32.dp),
        contentPadding = PaddingValues(0.dp)
    ) {
        Text("QR", color = Primary, fontSize = 12.sp)
    }
}

fun formatDateInput(input: String): String {
    val digits = input.filter { it.isDigit() }.take(8)

    return buildString {
        digits.forEachIndexed { index, char ->
            if (index == 2 || index == 4) append("/")
            append(char)
        }
    }
}

fun generateQrBitmap(
    context: Context,
    text: String,
    size: Int = 512
): Bitmap {
    val hints = EnumMap<EncodeHintType, Any>(EncodeHintType::class.java).apply {
        put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.H)
        put(EncodeHintType.MARGIN, 2)
    }

    val bits = QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints)
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)

    for (x in 0 until size) {
        for (y in 0 until size) {
            bitmap.setPixel(
                x,
                y,
                if (bits[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            )
        }
    }

    val logo = BitmapFactory.decodeResource(context.resources, R.drawable.agyo)
    val canvas = Canvas(bitmap)

    val logoSize = (size * 0.20f).toInt()
    val left = (size - logoSize) / 2f
    val top = (size - logoSize) / 2f
    val padding = size * 0.025f

    val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.FILL
    }

    canvas.drawRoundRect(
        RectF(
            left - padding,
            top - padding,
            left + logoSize + padding,
            top + logoSize + padding
        ),
        size * 0.035f,
        size * 0.035f,
        backgroundPaint
    )

    val scaledLogo = Bitmap.createScaledBitmap(logo, logoSize, logoSize, true)
    canvas.drawBitmap(scaledLogo, left, top, null)

    return bitmap
}

fun saveQrToGallery(context: Context, bitmap: Bitmap, fileName: String) {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, "$fileName.png")
        put(MediaStore.Images.Media.MIME_TYPE, "image/png")
        put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Member QR Codes")
    }

    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)

    if (uri != null) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        Toast.makeText(context, "QR code downloaded", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Failed to download QR code", Toast.LENGTH_SHORT).show()
    }
}

fun parseGeneratedMemberQr(qrText: String, members: List<MemberItem>): MemberItem? {
    if (!qrText.startsWith("MEMBER_ID:")) return null

    val parts = qrText.split("|")
    if (parts.size != 2) return null

    val id = parts[0].removePrefix("MEMBER_ID:").toIntOrNull() ?: return null
    val name = parts[1].removePrefix("NAME:")

    return members.firstOrNull { member ->
        member.id == id && "${member.firstName} ${member.lastName}" == name
    }
}

fun decodeQrFromImage(context: Context, uri: Uri): String? {
    val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream)
    } ?: return null

    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)

    val source = RGBLuminanceSource(bitmap.width, bitmap.height, pixels)
    val binaryBitmap = BinaryBitmap(HybridBinarizer(source))

    return try {
        MultiFormatReader().decode(binaryBitmap).text
    } catch (e: Exception) {
        null
    }
}

fun currentTimestamp(): String {
    return SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault()).format(Date())
}

fun csvSafe(value: String?): String {
    val text = value.orEmpty().replace("\"", "\"\"")
    return "\"$text\""
}

fun exportMembersAsCsv(context: Context, memberList: List<MemberItem>) {
    val csv = StringBuilder()
    csv.appendLine("MEMBER_ID,FIRST_NAME,LAST_NAME,BIRTHDATE,GENDER,ZONE,LOCATION,CONTACT,ROLE")

    memberList.forEach { member ->
        csv.appendLine(
            listOf(
                member.id.toString(),
                member.firstName,
                member.lastName,
                member.birthdate.orEmpty(),
                member.gender.orEmpty(),
                member.zone,
                member.address,
                member.contact,
                member.role
            ).joinToString(",") { csvSafe(it) }
        )
    }

    val fileName = "members_${System.currentTimeMillis()}.csv"
    val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, "text/csv")
        put(MediaStore.Downloads.RELATIVE_PATH, "Download")
    }

    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)

    if (uri != null) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csv.toString().toByteArray())
        }
        Toast.makeText(context, "Members CSV exported to Downloads", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Failed to export members CSV", Toast.LENGTH_SHORT).show()
    }
}

fun exportEventsAsCsv(
    context: Context,
    eventList: List<EventItem>,
    memberList: List<MemberItem>,
    attendanceList: List<AttendanceItem>
) {
    val csv = StringBuilder()
    csv.appendLine("EVENT_ID,EVENT_NAME,EVENT_DATE,EVENT_LOCATION,EVENT_DESCRIPTION,TOTAL_ATTENDEES,MEMBER_ID,MEMBER_NAME,CHECK_IN_TIME")

    eventList.forEach { event ->
        val eventRecords = attendanceList.filter { it.eventId == event.id }

        if (eventRecords.isEmpty()) {
            csv.appendLine(
                listOf(
                    event.id.toString(),
                    event.name,
                    event.date,
                    event.location.orEmpty(),
                    event.description,
                    "0",
                    "",
                    "",
                    ""
                ).joinToString(",") { csvSafe(it) }
            )
        } else {
            eventRecords.forEach { attendance ->
                val member = memberList.firstOrNull { it.id == attendance.memberId }

                csv.appendLine(
                    listOf(
                        event.id.toString(),
                        event.name,
                        event.date,
                        event.location.orEmpty(),
                        event.description,
                        eventRecords.size.toString(),
                        attendance.memberId.toString(),
                        member?.let { "${it.firstName} ${it.lastName}" }.orEmpty(),
                        attendance.timestamp
                    ).joinToString(",") { csvSafe(it) }
                )
            }
        }
    }

    val fileName = "events_${System.currentTimeMillis()}.csv"
    val values = ContentValues().apply {
        put(MediaStore.Downloads.DISPLAY_NAME, fileName)
        put(MediaStore.Downloads.MIME_TYPE, "text/csv")
        put(MediaStore.Downloads.RELATIVE_PATH, "Download")
    }

    val uri = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)

    if (uri != null) {
        context.contentResolver.openOutputStream(uri)?.use { stream ->
            stream.write(csv.toString().toByteArray())
        }
        Toast.makeText(context, "Events CSV exported to Downloads", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "Failed to export events CSV", Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun InlineQrScanner(
    enabled: Boolean,
    onQrScanned: (String) -> Unit
) {
    var lastScannedText by remember { mutableStateOf<String?>(null) }

    if (!enabled) return

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
        factory = { context ->
            DecoratedBarcodeView(context).apply {
                statusView.text = "Place QR code inside the square"

                decodeContinuous(object : BarcodeCallback {
                    override fun barcodeResult(result: BarcodeResult?) {
                        val text = result?.text ?: return

                        if (text != lastScannedText) {
                            lastScannedText = text
                            onQrScanned(text)
                        }
                    }

                    override fun possibleResultPoints(resultPoints: MutableList<ResultPoint>?) {}
                })

                resume()
            }
        },
        update = { scanner ->
            if (enabled) scanner.resume() else scanner.pause()
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Events(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val eventPref = context.getSharedPreferences("events", Context.MODE_PRIVATE)
    val memberPref = context.getSharedPreferences("members", Context.MODE_PRIVATE)
    val attendancePref = context.getSharedPreferences("attendance", Context.MODE_PRIVATE)
    val gson = Gson()

    var eventList by remember {
        mutableStateOf(
            try {
                val json = eventPref.getString("data", "[]") ?: "[]"
                gson.fromJson<List<EventItem>>(
                    json,
                    object : TypeToken<List<EventItem>>() {}.type
                ) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        )
    }

    var memberList by remember {
        mutableStateOf(
            try {
                val json = memberPref.getString("data", "[]") ?: "[]"
                gson.fromJson<List<MemberItem>>(
                    json,
                    object : TypeToken<List<MemberItem>>() {}.type
                ) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        )
    }

    var attendanceList by remember {
        mutableStateOf(
            try {
                val json = attendancePref.getString("data", "[]") ?: "[]"
                gson.fromJson<List<AttendanceItem>>(
                    json,
                    object : TypeToken<List<AttendanceItem>>() {}.type
                ) ?: emptyList()
            } catch (e: Exception) {
                emptyList()
            }
        )
    }

    fun saveEvents(list: List<EventItem>) {
        eventPref.edit().putString("data", gson.toJson(list)).apply()
    }

    fun saveMembers(list: List<MemberItem>) {
        memberPref.edit().putString("data", gson.toJson(list)).apply()
    }

    fun saveAttendance(list: List<AttendanceItem>) {
        attendancePref.edit().putString("data", gson.toJson(list)).apply()
    }

    var selectedIndex by remember { mutableStateOf(0) }

    var eventName by remember { mutableStateOf("") }
    var eventDate by remember { mutableStateOf("01/05/2026") }
    var eventLocation by remember { mutableStateOf("") }
    var eventDesc by remember { mutableStateOf("") }

    var eventToDelete by remember { mutableStateOf<EventItem?>(null) }
    var memberToDelete by remember { mutableStateOf<MemberItem?>(null) }
    var confirmClearRecords by remember { mutableStateOf(false) }

    var searchQuery by remember { mutableStateOf("") }
    var manualSearchQuery by remember { mutableStateOf("") }
    var selectedManualMemberId by remember { mutableStateOf<Int?>(null) }

    var editingMemberId by remember { mutableStateOf<Int?>(null) }
    var selectedQrMember by remember { mutableStateOf<MemberItem?>(null) }
    var selectedEventId by remember { mutableStateOf<Int?>(null) }
    var selectedEventExpanded by remember { mutableStateOf(false) }

    var recordSelectedEventId by remember { mutableStateOf<Int?>(null) }
    var recordEventExpanded by remember { mutableStateOf(false) }
    var recordSearchQuery by remember { mutableStateOf("") }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    var firstName by remember { mutableStateOf("") }
    var lastName by remember { mutableStateOf("") }
    var birthdate by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf("Male") }
    var genderExpanded by remember { mutableStateOf(false) }
    var address by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var zone by remember { mutableStateOf("Zone 1") }
    var role by remember { mutableStateOf("Member") }
    var expanded by remember { mutableStateOf(false) }

    val genderOptions = listOf("Male", "Female")

    val zones = listOf(
        "Zone 1", "Zone 2", "Zone 3", "Zone 4", "Zone 5",
        "Zone 6", "Zone 7", "Zone 8", "Zone 9", "Zone 10",
        "YSL", "SOFA"
    )

    val filteredMembers = memberList.filter { member ->
        val fullName = "${member.firstName} ${member.lastName}"
        searchQuery.isBlank() ||
                fullName.contains(searchQuery, ignoreCase = true) ||
                member.address.contains(searchQuery, ignoreCase = true) ||
                member.zone.contains(searchQuery, ignoreCase = true) ||
                member.contact.contains(searchQuery, ignoreCase = true) ||
                member.gender.orEmpty().contains(searchQuery, ignoreCase = true)
    }

    fun clearMemberForm() {
        editingMemberId = null
        firstName = ""
        lastName = ""
        birthdate = ""
        gender = "Male"
        address = ""
        contact = ""
        role = "Member"
        zone = "Zone 1"
    }

    fun checkInMember(member: MemberItem) {
        val eventId = selectedEventId

        if (eventId == null) {
            Toast.makeText(context, "Please select an event first", Toast.LENGTH_SHORT).show()
            return
        }

        val eventExists = eventList.any { it.id == eventId }
        val memberExists = memberList.any { it.id == member.id }

        if (!eventExists || !memberExists) {
            Toast.makeText(context, "Invalid event or member", Toast.LENGTH_SHORT).show()
            return
        }

        val alreadyCheckedIn = attendanceList.any {
            it.eventId == eventId && it.memberId == member.id
        }

        if (alreadyCheckedIn) {
            Toast.makeText(context, "${member.firstName} is already checked in", Toast.LENGTH_SHORT).show()
            return
        }

        val updated = attendanceList + AttendanceItem(
            eventId = eventId,
            memberId = member.id,
            timestamp = currentTimestamp()
        )

        attendanceList = updated
        saveAttendance(updated)

        Toast.makeText(context, "${member.firstName} checked in", Toast.LENGTH_SHORT).show()
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted

        if (!granted) {
            Toast.makeText(context, "Camera permission is required for QR scanning", Toast.LENGTH_SHORT).show()
        }
    }

    val uploadQrLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        val qrText = decodeQrFromImage(context, uri)
        val member = qrText?.let { parseGeneratedMemberQr(it, memberList) }

        if (member == null) {
            Toast.makeText(context, "Invalid QR image or unregistered member", Toast.LENGTH_SHORT).show()
        } else {
            checkInMember(member)
        }
    }

    val navItems = listOf(
        NavItem("Events", Icons.Default.Event),
        NavItem("Members", Icons.Default.Group),
        NavItem("Attendance", Icons.Default.CheckCircle),
        NavItem("Records", Icons.Default.List)
    )

    selectedQrMember?.let { member ->
        val qrText = "MEMBER_ID:${member.id}|NAME:${member.firstName} ${member.lastName}"
        val qrBitmap = remember(qrText) { generateQrBitmap(context, qrText) }

        AlertDialog(
            onDismissRequest = { selectedQrMember = null },
            title = { Text("${member.firstName} ${member.lastName}") },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Image(
                        bitmap = qrBitmap.asImageBitmap(),
                        contentDescription = "Member QR Code",
                        modifier = Modifier.size(240.dp)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Button(
                        onClick = {
                            saveQrToGallery(
                                context = context,
                                bitmap = qrBitmap,
                                fileName = "QR_${member.id}_${member.firstName}_${member.lastName}"
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                    ) {
                        Text("Download QR Code")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedQrMember = null }) {
                    Text("Close")
                }
            }
        )
    }

    eventToDelete?.let { event ->
        AlertDialog(
            onDismissRequest = { eventToDelete = null },
            title = { Text("Delete Event?") },
            text = {
                Text("Are you sure you want to delete ${event.name}? This will also remove its attendance records.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedEvents = eventList.filter { it.id != event.id }
                        val updatedAttendance = attendanceList.filter { it.eventId != event.id }

                        eventList = updatedEvents
                        attendanceList = updatedAttendance

                        saveEvents(updatedEvents)
                        saveAttendance(updatedAttendance)

                        if (selectedEventId == event.id) selectedEventId = null
                        if (recordSelectedEventId == event.id) recordSelectedEventId = null

                        eventToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Danger),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { eventToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    memberToDelete?.let { member ->
        AlertDialog(
            onDismissRequest = { memberToDelete = null },
            title = { Text("Delete Member?") },
            text = {
                Text("Are you sure you want to delete ${member.firstName} ${member.lastName}? This will also remove this member's attendance records.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedMembers = memberList.filter { it.id != member.id }
                        val updatedAttendance = attendanceList.filter { it.memberId != member.id }

                        memberList = updatedMembers
                        attendanceList = updatedAttendance

                        saveMembers(updatedMembers)
                        saveAttendance(updatedAttendance)

                        if (editingMemberId == member.id) {
                            clearMemberForm()
                        }

                        memberToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Danger),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { memberToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (confirmClearRecords) {
        AlertDialog(
            onDismissRequest = { confirmClearRecords = false },
            title = { Text("Clear Records?") },
            text = {
                Text("Are you sure you want to clear all attendance records? Events and members will remain saved.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        attendanceList = emptyList()
                        saveAttendance(emptyList())
                        recordSearchQuery = ""
                        confirmClearRecords = false
                        Toast.makeText(context, "All attendance records cleared", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Danger),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearRecords = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = Background,
        bottomBar = {
            NavigationBar(containerColor = SurfaceWhite) {
                navItems.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = selectedIndex == index,
                        onClick = { selectedIndex = index },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label
                            )
                        },
                        label = {
                            Text(item.label, fontSize = 10.sp)
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Primary,
                            selectedTextColor = Primary,
                            indicatorColor = Primary.copy(alpha = 0.12f),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            Surface(
                color = Primary,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Parish Youth Apostolate", color = Color.White, fontSize = 18.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Attendance System",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 13.sp
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (selectedIndex) {
                    0 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            AppCard {
                                SectionTitle("Create Event")

                                Spacer(modifier = Modifier.height(14.dp))

                                OutlinedTextField(
                                    value = eventName,
                                    onValueChange = { eventName = it },
                                    placeholder = { Text("Event Name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = eventDate,
                                    onValueChange = { eventDate = formatDateInput(it) },
                                    placeholder = { Text("dd/mm/yyyy") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = eventLocation,
                                    onValueChange = { eventLocation = it },
                                    placeholder = { Text("Location") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = eventDesc,
                                    onValueChange = { eventDesc = it },
                                    placeholder = { Text("Description") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = {
                                        val cleanName = eventName.trim()

                                        if (cleanName.isBlank()) {
                                            Toast.makeText(context, "Event name is required", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }

                                        val duplicateEvent = eventList.any {
                                            it.name.trim().equals(cleanName, ignoreCase = true)
                                        }

                                        if (duplicateEvent) {
                                            Toast.makeText(context, "Event name already exists", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }

                                        val newEvent = EventItem(
                                            id = (eventList.maxOfOrNull { it.id } ?: 0) + 1,
                                            name = cleanName,
                                            date = eventDate,
                                            location = eventLocation,
                                            description = eventDesc
                                        )

                                        val updated = eventList + newEvent
                                        eventList = updated
                                        saveEvents(updated)

                                        eventName = ""
                                        eventDate = "01/05/2026"
                                        eventLocation = ""
                                        eventDesc = ""
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                                ) {
                                    Text("+ Create Event")
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text("Events (${eventList.size})", color = TextDark, fontSize = 16.sp)

                            Spacer(modifier = Modifier.height(10.dp))

                            eventList.forEach { event ->
                                AppCard(modifier = Modifier.padding(vertical = 6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(event.name, color = TextDark, fontSize = 16.sp)
                                            Text(event.date, color = TextMuted, fontSize = 12.sp)

                                            if (!event.location.isNullOrBlank()) {
                                                Text("Location: ${event.location}", color = TextMuted, fontSize = 12.sp)
                                            }

                                            if (event.description.isNotBlank()) {
                                                Text(event.description, color = TextMuted, fontSize = 12.sp)
                                            }
                                        }

                                        Row {
                                            SmallIconButton(
                                                icon = Icons.Default.Edit,
                                                tint = Primary,
                                                contentDescription = "Edit event",
                                                onClick = {
                                                    eventName = event.name
                                                    eventDate = event.date
                                                    eventLocation = event.location ?: ""
                                                    eventDesc = event.description

                                                    val updatedEvents = eventList.filter { it.id != event.id }
                                                    val updatedAttendance = attendanceList.filter { it.eventId != event.id }

                                                    eventList = updatedEvents
                                                    attendanceList = updatedAttendance

                                                    saveEvents(updatedEvents)
                                                    saveAttendance(updatedAttendance)

                                                    if (selectedEventId == event.id) selectedEventId = null
                                                    if (recordSelectedEventId == event.id) recordSelectedEventId = null
                                                }
                                            )

                                            SmallIconButton(
                                                icon = Icons.Default.Delete,
                                                tint = Danger,
                                                contentDescription = "Delete event",
                                                onClick = {
                                                    eventToDelete = event
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            AppCard {
                                SectionTitle(if (editingMemberId == null) "Add Member" else "Update Member")

                                Spacer(modifier = Modifier.height(14.dp))

                                Row {
                                    OutlinedTextField(
                                        value = firstName,
                                        onValueChange = { firstName = it },
                                        placeholder = { Text("First Name") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )

                                    Spacer(modifier = Modifier.width(8.dp))

                                    OutlinedTextField(
                                        value = lastName,
                                        onValueChange = { lastName = it },
                                        placeholder = { Text("Last Name") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f)
                                    )
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = birthdate,
                                    onValueChange = { birthdate = formatDateInput(it) },
                                    placeholder = { Text("dd/mm/yyyy") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                ExposedDropdownMenuBox(
                                    expanded = genderExpanded,
                                    onExpandedChange = { genderExpanded = !genderExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = gender,
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )

                                    ExposedDropdownMenu(
                                        expanded = genderExpanded,
                                        onDismissRequest = { genderExpanded = false }
                                    ) {
                                        genderOptions.forEach { option ->
                                            DropdownMenuItem(
                                                text = { Text(option) },
                                                onClick = {
                                                    gender = option
                                                    genderExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = address,
                                    onValueChange = { address = it },
                                    placeholder = { Text("Address") },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = contact,
                                    onValueChange = { contact = it },
                                    placeholder = { Text("Contact Number") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(10.dp))

                                ExposedDropdownMenuBox(
                                    expanded = expanded,
                                    onExpandedChange = { expanded = !expanded }
                                ) {
                                    OutlinedTextField(
                                        value = zone,
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )

                                    ExposedDropdownMenu(
                                        expanded = expanded,
                                        onDismissRequest = { expanded = false }
                                    ) {
                                        zones.forEach { zoneItem ->
                                            DropdownMenuItem(
                                                text = { Text(zoneItem) },
                                                onClick = {
                                                    zone = zoneItem
                                                    expanded = false
                                                }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))

                                OutlinedTextField(
                                    value = role,
                                    onValueChange = { role = it },
                                    placeholder = { Text("Role") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Spacer(modifier = Modifier.height(14.dp))

                                Button(
                                    onClick = {
                                        val cleanFirstName = firstName.trim()
                                        val cleanLastName = lastName.trim()

                                        if (cleanFirstName.isBlank() || cleanLastName.isBlank()) {
                                            Toast.makeText(context, "First name and last name are required", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }

                                        val duplicateMember = memberList.any { member ->
                                            val sameName =
                                                member.firstName.trim().equals(cleanFirstName, ignoreCase = true) &&
                                                        member.lastName.trim().equals(cleanLastName, ignoreCase = true)

                                            sameName && member.id != editingMemberId
                                        }

                                        if (duplicateMember) {
                                            Toast.makeText(context, "Member name already exists", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }

                                        val updatedMember = MemberItem(
                                            id = editingMemberId ?: ((memberList.maxOfOrNull { it.id } ?: 0) + 1),
                                            firstName = cleanFirstName,
                                            lastName = cleanLastName,
                                            birthdate = birthdate,
                                            gender = gender,
                                            address = address,
                                            contact = contact,
                                            zone = zone,
                                            role = role
                                        )

                                        val updated = if (editingMemberId == null) {
                                            memberList + updatedMember
                                        } else {
                                            memberList.map { member ->
                                                if (member.id == editingMemberId) updatedMember else member
                                            }
                                        }

                                        memberList = updated
                                        saveMembers(updated)
                                        clearMemberForm()
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                                ) {
                                    Text(if (editingMemberId == null) "+ Add Member" else "Update Member")
                                }

                                if (editingMemberId != null) {
                                    Spacer(modifier = Modifier.height(8.dp))

                                    OutlinedButton(
                                        onClick = { clearMemberForm() },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text("Cancel Update")
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search member") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                textStyle = TextStyle(fontSize = 13.sp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(56.dp)
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            Text("Members (${filteredMembers.size})", color = TextDark, fontSize = 16.sp)

                            Spacer(modifier = Modifier.height(10.dp))

                            if (filteredMembers.isEmpty()) {
                                AppCard {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.Person,
                                            contentDescription = null,
                                            tint = TextMuted.copy(alpha = 0.45f),
                                            modifier = Modifier.size(44.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("No members found", color = TextMuted, fontSize = 14.sp)
                                    }
                                }
                            } else {
                                filteredMembers.forEach { member ->
                                    AppCard(modifier = Modifier.padding(vertical = 6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        "${member.firstName} ${member.lastName}",
                                                        color = TextDark,
                                                        fontSize = 16.sp
                                                    )

                                                    Spacer(modifier = Modifier.width(8.dp))

                                                    ZoneBadge(member.zone)
                                                }

                                                InfoLine(
                                                    icon = Icons.Default.Person,
                                                    text = "${member.role} • ${member.gender.orEmpty()}"
                                                )

                                                InfoLine(
                                                    icon = Icons.Default.Event,
                                                    text = member.birthdate.orEmpty()
                                                )

                                                InfoLine(
                                                    icon = Icons.Default.List,
                                                    text = member.address
                                                )

                                                InfoLine(
                                                    icon = Icons.Default.CheckCircle,
                                                    text = member.contact
                                                )

                                                Spacer(modifier = Modifier.height(6.dp))

                                                Text(
                                                    text = "ID: ${member.id}",
                                                    color = Primary.copy(alpha = 0.8f),
                                                    fontSize = 11.sp
                                                )
                                            }

                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally
                                            ) {
                                                QrTextIcon {
                                                    selectedQrMember = member
                                                }

                                                SmallIconButton(
                                                    icon = Icons.Default.Edit,
                                                    tint = Primary,
                                                    contentDescription = "Update member",
                                                    onClick = {
                                                        editingMemberId = member.id
                                                        firstName = member.firstName
                                                        lastName = member.lastName
                                                        birthdate = member.birthdate ?: ""
                                                        gender = member.gender ?: "Male"
                                                        address = member.address
                                                        contact = member.contact
                                                        zone = member.zone
                                                        role = member.role
                                                    }
                                                )

                                                SmallIconButton(
                                                    icon = Icons.Default.Delete,
                                                    tint = Danger,
                                                    contentDescription = "Delete member",
                                                    onClick = {
                                                        memberToDelete = member
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        val selectedEvent = eventList.firstOrNull { it.id == selectedEventId }
                        val validAttendanceList = attendanceList.filter { attendance ->
                            eventList.any { it.id == attendance.eventId } &&
                                    memberList.any { it.id == attendance.memberId }
                        }
                        val checkedInForEvent = validAttendanceList.filter { it.eventId == selectedEventId }
                        val checkedInMemberIds = checkedInForEvent.map { it.memberId }.toSet()

                        val manualSearchMembers = if (manualSearchQuery.isBlank()) {
                            emptyList()
                        } else {
                            memberList.filter { member ->
                                val fullName = "${member.firstName} ${member.lastName}"
                                fullName.contains(manualSearchQuery, ignoreCase = true) ||
                                        member.zone.contains(manualSearchQuery, ignoreCase = true) ||
                                        member.address.contains(manualSearchQuery, ignoreCase = true) ||
                                        member.contact.contains(manualSearchQuery, ignoreCase = true)
                            }
                        }

                        val selectedManualMember = memberList.firstOrNull { it.id == selectedManualMemberId }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            SectionTitle("Attendance")

                            Spacer(modifier = Modifier.height(12.dp))

                            AppCard {
                                ExposedDropdownMenuBox(
                                    expanded = selectedEventExpanded,
                                    onExpandedChange = { selectedEventExpanded = !selectedEventExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = selectedEvent?.let { "${it.name} - ${it.date}" } ?: "",
                                        onValueChange = {},
                                        readOnly = true,
                                        label = { Text("Select Event") },
                                        placeholder = { Text("Choose event") },
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = selectedEventExpanded)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )

                                    ExposedDropdownMenu(
                                        expanded = selectedEventExpanded,
                                        onDismissRequest = { selectedEventExpanded = false }
                                    ) {
                                        if (selectedEventId != null) {
                                            DropdownMenuItem(
                                                text = { Text("No event selected") },
                                                onClick = {
                                                    selectedEventId = null
                                                    selectedEventExpanded = false
                                                    manualSearchQuery = ""
                                                    selectedManualMemberId = null
                                                }
                                            )
                                        }

                                        eventList.forEach { event ->
                                            DropdownMenuItem(
                                                text = { Text("${event.name} - ${event.date}") },
                                                onClick = {
                                                    selectedEventId = event.id
                                                    selectedEventExpanded = false
                                                    manualSearchQuery = ""
                                                    selectedManualMemberId = null
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (selectedEventId == null) {
                                Text("Choose an event to begin attendance", color = TextMuted, fontSize = 14.sp)
                            } else {
                                Text(
                                    text = "Checked In (${checkedInForEvent.size}/${memberList.size})",
                                    color = TextDark,
                                    fontSize = 16.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                if (!hasCameraPermission) {
                                    Button(
                                        onClick = {
                                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = Primary)
                                    ) {
                                        Text("Allow Camera Scanner")
                                    }
                                } else {
                                    AppCard {
                                        InlineQrScanner(
                                            enabled = true,
                                            onQrScanned = { qrText ->
                                                val member = parseGeneratedMemberQr(qrText, memberList)

                                                if (member == null) {
                                                    Toast.makeText(
                                                        context,
                                                        "Invalid QR code or unregistered member",
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                } else {
                                                    checkInMember(member)
                                                }
                                            }
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedButton(
                                    onClick = { uploadQrLauncher.launch("image/*") },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Upload QR Image")
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                SectionTitle("Manual Check-In")

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedTextField(
                                    value = manualSearchQuery,
                                    onValueChange = {
                                        manualSearchQuery = it
                                        selectedManualMemberId = null
                                    },
                                    placeholder = { Text("Search registered member name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    textStyle = TextStyle(fontSize = 13.sp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                if (manualSearchQuery.isBlank()) {
                                    Text("Search a member name, then tap the name to select them.", color = TextMuted, fontSize = 12.sp)
                                } else if (manualSearchMembers.isEmpty()) {
                                    Text("No registered member found", color = TextMuted, fontSize = 12.sp)
                                } else {
                                    Text("Tap a name to select:", color = TextMuted, fontSize = 12.sp)

                                    Spacer(modifier = Modifier.height(8.dp))

                                    manualSearchMembers.forEach { member ->
                                        val isSelected = selectedManualMemberId == member.id

                                        Card(
                                            shape = RoundedCornerShape(14.dp),
                                            colors = CardDefaults.cardColors(
                                                containerColor = if (isSelected) {
                                                    Primary.copy(alpha = 0.12f)
                                                } else {
                                                    SurfaceWhite
                                                }
                                            ),
                                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .clickable {
                                                    selectedManualMemberId = member.id
                                                }
                                        ) {
                                            Column(modifier = Modifier.padding(14.dp)) {
                                                Text("${member.firstName} ${member.lastName}", color = TextDark, fontSize = 16.sp)
                                                Text("${member.zone} | ${member.contact}", color = TextMuted, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                if (selectedManualMember != null) {
                                    val isCheckedIn = selectedManualMember.id in checkedInMemberIds
                                    val attendance = checkedInForEvent.firstOrNull {
                                        it.memberId == selectedManualMember.id
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    AppCard {
                                        Text(
                                            "${selectedManualMember.firstName} ${selectedManualMember.lastName}",
                                            color = TextDark,
                                            fontSize = 18.sp
                                        )
                                        Text("Zone: ${selectedManualMember.zone}", color = TextMuted, fontSize = 12.sp)

                                        if (isCheckedIn) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Checked in: ${attendance?.timestamp.orEmpty()}",
                                                color = Success,
                                                fontSize = 12.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Button(
                                            onClick = { checkInMember(selectedManualMember) },
                                            enabled = !isCheckedIn,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = if (isCheckedIn) TextMuted else Primary
                                            )
                                        ) {
                                            Text(if (isCheckedIn) "Already Checked In" else "Check In This Member")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    3 -> {
                        val validAttendanceList = attendanceList.filter { attendance ->
                            eventList.any { it.id == attendance.eventId } &&
                                    memberList.any { it.id == attendance.memberId }
                        }

                        val recordEventRecords = if (recordSelectedEventId == null) {
                            emptyList()
                        } else {
                            validAttendanceList.filter { it.eventId == recordSelectedEventId }
                        }

                        val filteredRecordItems = recordEventRecords.filter { attendance ->
                            val member = memberList.firstOrNull { it.id == attendance.memberId }
                            val memberName = member?.let { "${it.firstName} ${it.lastName}" }.orEmpty()

                            recordSearchQuery.isBlank() ||
                                    memberName.contains(recordSearchQuery, ignoreCase = true)
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            AppCard {
                                Text("Filter by Event", color = TextDark, fontSize = 14.sp)

                                Spacer(modifier = Modifier.height(8.dp))

                                ExposedDropdownMenuBox(
                                    expanded = recordEventExpanded,
                                    onExpandedChange = { recordEventExpanded = !recordEventExpanded }
                                ) {
                                    OutlinedTextField(
                                        value = eventList.firstOrNull { it.id == recordSelectedEventId }
                                            ?.let { "${it.name} - ${it.date}" }
                                            ?: "Choose Event",
                                        onValueChange = {},
                                        readOnly = true,
                                        shape = RoundedCornerShape(12.dp),
                                        trailingIcon = {
                                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = recordEventExpanded)
                                        },
                                        modifier = Modifier
                                            .menuAnchor()
                                            .fillMaxWidth()
                                    )

                                    ExposedDropdownMenu(
                                        expanded = recordEventExpanded,
                                        onDismissRequest = { recordEventExpanded = false }
                                    ) {
                                        if (recordSelectedEventId != null) {
                                            DropdownMenuItem(
                                                text = { Text("No event selected") },
                                                onClick = {
                                                    recordSelectedEventId = null
                                                    recordSearchQuery = ""
                                                    recordEventExpanded = false
                                                }
                                            )
                                        }

                                        eventList.forEach { event ->
                                            DropdownMenuItem(
                                                text = { Text("${event.name} - ${event.date}") },
                                                onClick = {
                                                    recordSelectedEventId = event.id
                                                    recordSearchQuery = ""
                                                    recordEventExpanded = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            AppCard {
                                Text("Summary", color = TextDark, fontSize = 20.sp)

                                Spacer(modifier = Modifier.height(14.dp))

                                Row {
                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Primary.copy(alpha = 0.10f)),
                                        modifier = Modifier
                                            .width(112.dp)
                                            .height(72.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text("${eventList.size}", fontSize = 22.sp, color = Primary)
                                            Text("Total Events", fontSize = 11.sp, color = Primary)
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(10.dp))

                                    Card(
                                        shape = RoundedCornerShape(12.dp),
                                        colors = CardDefaults.cardColors(containerColor = Success.copy(alpha = 0.10f)),
                                        modifier = Modifier
                                            .width(112.dp)
                                            .height(72.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.fillMaxSize(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text("${memberList.size}", fontSize = 22.sp, color = Success)
                                            Text("Total Members", fontSize = 11.sp, color = Success)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        exportEventsAsCsv(
                                            context = context,
                                            eventList = eventList,
                                            memberList = memberList,
                                            attendanceList = validAttendanceList
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Success),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Export Events")
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                IconButton(
                                    onClick = {
                                        confirmClearRecords = true
                                    },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Clear All",
                                        tint = Danger
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = {
                                    exportMembersAsCsv(
                                        context = context,
                                        memberList = memberList
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Export Members CSV")
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (recordSelectedEventId != null && recordEventRecords.isNotEmpty()) {
                                OutlinedTextField(
                                    value = recordSearchQuery,
                                    onValueChange = { recordSearchQuery = it },
                                    placeholder = { Text("Search attendee name") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    textStyle = TextStyle(fontSize = 13.sp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                )

                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            AppCard {
                                if (recordSelectedEventId == null) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.List,
                                            contentDescription = "Choose event",
                                            tint = TextMuted.copy(alpha = 0.5f),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("Choose an event to view records", color = TextMuted, fontSize = 14.sp)
                                    }
                                } else if (recordEventRecords.isEmpty()) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 18.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.List,
                                            contentDescription = "No records",
                                            tint = TextMuted.copy(alpha = 0.5f),
                                            modifier = Modifier.size(48.dp)
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text("No attendance records for this event", color = TextMuted, fontSize = 14.sp)
                                    }
                                } else if (filteredRecordItems.isEmpty()) {
                                    Text("No attendee found.", color = TextMuted, fontSize = 13.sp)
                                } else {
                                    Text(
                                        "Attendance Records",
                                        color = TextDark,
                                        fontSize = 16.sp
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    filteredRecordItems.forEach { attendance ->
                                        val member = memberList.firstOrNull { it.id == attendance.memberId }

                                        Card(
                                            shape = RoundedCornerShape(12.dp),
                                            colors = CardDefaults.cardColors(containerColor = Background),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    member?.let { "${it.firstName} ${it.lastName}" } ?: "Unknown Member",
                                                    color = TextDark,
                                                    fontSize = 16.sp
                                                )

                                                Text(
                                                    attendance.timestamp,
                                                    color = Success,
                                                    fontSize = 12.sp
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        "Total Attendance Records: ${recordEventRecords.size}",
                                        color = TextMuted,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
