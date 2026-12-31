package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.StudentEntity
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OnGoldContainer
import java.io.File

@Composable
fun AiPreviewNoticeBanner(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = GoldContainer,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = if (compact) 8.dp else 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.AutoAwesome,
                contentDescription = null,
                tint = OnGoldContainer,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (compact)
                    "Sample AI Preview • Enable Firebase in AI Studio to connect live Gemini AI."
                else
                    "AI Sample Preview — Live Gemini tutoring, timetable generation & script OCR require Firebase. Currently showing structured sample responses.",
                style = MaterialTheme.typography.bodySmall,
                color = OnGoldContainer,
                maxLines = if (compact) 2 else 3,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun StudyProBrandMark(size: Dp = 44.dp, showText: Boolean = true) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_academy_crest),
            contentDescription = "Study Pro Academy Crest",
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), CircleShape),
            contentScale = ContentScale.Crop
        )
        if (showText) {
            Column {
                Text(
                    text = "STUDY PRO",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "ZIMSEC O & A Level Academy",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun StudentPhotoAvatar(
    photoPath: String,
    fullName: String,
    size: Dp = 48.dp,
    borderColor: Color = GoldAccent,
    modifier: Modifier = Modifier
) {
    val file = File(photoPath)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(1.5.dp, borderColor, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoPath.isNotBlank() && file.exists()) {
            AsyncImage(
                model = file,
                contentDescription = "Photograph of $fullName",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            val initials = fullName.split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.first().uppercase() }
                .ifBlank { "SP" }
            Text(
                text = initials,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}

@Composable
fun DigitalStudentIdCard(
    student: StudentEntity,
    onExportPdf: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    onUpdatePhoto: (() -> Unit)? = null,
    onExpandFullScreen: (() -> Unit)? = null
) {
    var flipped by remember { mutableStateOf(false) }
    val rotation by animateFloatAsState(
        targetValue = if (flipped) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "id_card_flip"
    )
    val density = LocalDensity.current.density

    Card(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clip(RoundedCornerShape(22.dp))
            .clickable { flipped = !flipped }
            .testTag("digital_id_card"),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 5.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.25.dp, GoldAccent.copy(alpha = 0.65f))
    ) {
        if (rotation <= 90f) {
            DigitalIdFrontFace(
                student = student,
                onExportPdf = onExportPdf,
                onUpdatePhoto = onUpdatePhoto,
                onExpandFullScreen = onExpandFullScreen,
                onFlip = { flipped = true }
            )
        } else {
            Box(
                modifier = Modifier.graphicsLayer { rotationY = 180f }
            ) {
                DigitalIdBackFace(
                    student = student,
                    onExportPdf = onExportPdf,
                    onExpandFullScreen = onExpandFullScreen,
                    onFlip = { flipped = false }
                )
            }
        }
    }
}

@Composable
private fun DigitalIdFrontFace(
    student: StudentEntity,
    onExportPdf: (() -> Unit)?,
    onUpdatePhoto: (() -> Unit)?,
    onExpandFullScreen: (() -> Unit)?,
    onFlip: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.heightIn(min = 250.dp)) {
        // Collegiate Header Gradient
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(primary, primary.copy(alpha = 0.86f))
                    )
                )
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_academy_crest),
                        contentDescription = "Study Pro Crest",
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .border(1.dp, GoldAccent, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Column {
                        Text(
                            text = "STUDY PRO",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "OFFICIAL STUDENT ID",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldContainer
                        )
                    }
                }
                StatusPill(
                    label = student.status,
                    containerColor = if (student.status == "ACTIVE") Color(0xFFD9F3E4) else Color(0xFFFCE8E6),
                    contentColor = if (student.status == "ACTIVE") Color(0xFF0E532F) else Color(0xFF8C1D18)
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(GoldAccent, GoldContainer, GoldAccent)
                    )
                )
        )

        // Body
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            val file = File(student.photoPath)
            Box(modifier = Modifier.size(width = 88.dp, height = 108.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.5.dp, GoldAccent, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    if (student.photoPath.isNotBlank() && file.exists()) {
                        AsyncImage(
                            model = file,
                            contentDescription = "Student ID photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = "Placeholder photo",
                            modifier = Modifier.size(38.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (onUpdatePhoto != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .offset(x = 8.dp, y = 8.dp)
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onUpdatePhoto)
                            .testTag("id_card_photo_overlay_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primary,
                            border = BorderStroke(1.5.dp, Color.White),
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "Update student photo",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IdField("FULL NAME", student.fullName)
                IdField("STUDENT ID", student.studentCode, mono = true)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IdField("USERNAME", "@${student.username}", Modifier.weight(1f))
                    IdField("CLASS", student.formClass, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    IdField("LEVEL", student.level, Modifier.weight(1f))
                    IdField("ENROLLED", student.registrationDate, Modifier.weight(1f))
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = student.schoolName.ifBlank { "Study Pro Digital Academy" },
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FlipToBack,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = primary
                    )
                    Text(
                        text = "Tap card to flip for QR & subjects",
                        style = MaterialTheme.typography.labelSmall,
                        color = primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onExpandFullScreen != null) {
                    IconButton(
                        onClick = onExpandFullScreen,
                        modifier = Modifier.testTag("expand_id_fullscreen_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = "Open full-screen ID",
                            tint = primary
                        )
                    }
                }
                if (onExportPdf != null) {
                    TextButton(
                        onClick = onExportPdf,
                        modifier = Modifier.testTag("export_id_pdf_button")
                    ) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
                if (onExpandFullScreen == null && onExportPdf == null) {
                    IconButton(onClick = onFlip) {
                        Icon(
                            imageVector = Icons.Outlined.QrCode2,
                            contentDescription = "Show QR code and verification details",
                            tint = primary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DigitalIdBackFace(
    student: StudentEntity,
    onExportPdf: (() -> Unit)?,
    onExpandFullScreen: (() -> Unit)?,
    onFlip: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    Column(modifier = Modifier.heightIn(min = 250.dp)) {
        // Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(primary.copy(alpha = 0.92f), primary)
                    )
                )
                .padding(horizontal = 18.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "OFFICIAL VERIFICATION",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White
                    )
                    Text(
                        text = "QR Matrix • Enrolment • Barcode",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldContainer
                    )
                }
                StatusPill(
                    label = "BACK",
                    containerColor = GoldContainer,
                    contentColor = OnGoldContainer
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(GoldAccent, GoldContainer, GoldAccent)
                    )
                )
        )

        // Verification Body
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    VerificationQrMatrixCanvas(
                        studentCode = student.studentCode,
                        username = student.username,
                        moduleColor = primary,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(86.dp)
                    )
                }
                Text(
                    text = student.studentCode,
                    style = MaterialTheme.typography.labelSmall,
                    color = primary,
                    maxLines = 1
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "ENROLLED SUBJECTS (${student.subjects.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (student.subjects.isEmpty()) {
                    Text(
                        text = "No subjects listed",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val shown = student.subjects.take(4)
                    val remaining = student.subjects.size - shown.size
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        shown.forEach { subj ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            ) {
                                Text(
                                    text = subj,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (remaining > 0) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = GoldContainer
                            ) {
                                Text(
                                    text = "+$remaining more",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OnGoldContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "Certifies active enrolment at Study Pro Digital Academy for assessments and verification.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Linear Barcode Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            VerificationBarcodeCanvas(
                studentCode = student.studentCode,
                studentId = student.id,
                barColor = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(24.dp)
            )
            Text(
                text = "VERIFICATION CODE: ${student.studentCode}  •  STATUS: ${student.status}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(6.dp))
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FlipToFront,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = primary
                )
                Text(
                    text = "Tap to return to front",
                    style = MaterialTheme.typography.labelSmall,
                    color = primary
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (onExpandFullScreen != null) {
                    IconButton(onClick = onExpandFullScreen) {
                        Icon(
                            imageVector = Icons.Outlined.Fullscreen,
                            contentDescription = "Open full-screen ID",
                            tint = primary
                        )
                    }
                }
                if (onExportPdf != null) {
                    TextButton(onClick = onExportPdf) {
                        Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("PDF")
                    }
                }
                if (onExpandFullScreen == null && onExportPdf == null) {
                    IconButton(onClick = onFlip) {
                        Icon(
                            imageVector = Icons.Outlined.Badge,
                            contentDescription = "Flip back to front of ID",
                            tint = primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun VerificationQrMatrixCanvas(
    studentCode: String,
    username: String,
    moduleColor: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier
) {
    val gridCount = 15
    val seed = remember(studentCode, username) { "$studentCode:$username".hashCode() }
    Canvas(modifier = modifier) {
        val cellW = size.width / gridCount
        val cellH = size.height / gridCount
        for (r in 0 until gridCount) {
            for (col in 0 until gridCount) {
                val isCorner = (r < 4 && col < 4) ||
                    (r < 4 && col >= gridCount - 4) ||
                    (r >= gridCount - 4 && col < 4)
                val filled = if (isCorner) {
                    val lr = if (r >= gridCount - 4) r - (gridCount - 4) else r
                    val lc = if (col >= gridCount - 4) col - (gridCount - 4) else col
                    lr == 0 || lr == 3 || lc == 0 || lc == 3 || (lr in 1..2 && lc in 1..2 && (lr + lc) % 2 == 0)
                } else {
                    (((seed xor (r * 31 + col * 17)) * 2654435761L) and 0x7) < 4L
                }
                if (filled) {
                    drawRect(
                        color = moduleColor,
                        topLeft = Offset(col * cellW, r * cellH),
                        size = Size((cellW - 0.8f).coerceAtLeast(1f), (cellH - 0.8f).coerceAtLeast(1f))
                    )
                }
            }
        }
    }
}

@Composable
fun VerificationBarcodeCanvas(
    studentCode: String,
    studentId: Long,
    barColor: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier
) {
    val barSeed = remember(studentCode, studentId) { "$studentCode-$studentId" }
    Canvas(modifier = modifier) {
        var bx = 0f
        var bi = 0
        val unit = (size.width / 190f).coerceAtLeast(1f)
        while (bx < size.width) {
            val ch = barSeed[bi % barSeed.length].code
            val bw = if ((ch + bi) % 3 == 0) 2.2f * unit else 1.1f * unit
            drawRect(
                color = barColor,
                topLeft = Offset(bx, 0f),
                size = Size(bw.coerceAtMost(size.width - bx), size.height)
            )
            bx += bw + (if ((ch xor bi) % 2 == 0) 1.6f else 1.1f) * unit
            bi++
        }
    }
}

@Composable
fun DigitalIdFullScreenDialog(
    student: StudentEntity,
    onDismiss: () -> Unit,
    onExportPdf: () -> Unit,
    onUpdatePhoto: (() -> Unit)? = null
) {
    val primary = MaterialTheme.colorScheme.primary
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = primary
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(primary, primary.copy(alpha = 0.90f), Color(0xFF07221B))
                        )
                    )
                    .systemBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Digital Student ID",
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White
                            )
                            Text(
                                text = "Tap card to flip Front / Back",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldContainer
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("close_fullscreen_id_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = "Close full-screen ID",
                                tint = Color.White
                            )
                        }
                    }

                    // Centered Flip Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        DigitalStudentIdCard(
                            student = student,
                            onUpdatePhoto = onUpdatePhoto,
                            modifier = Modifier.widthIn(max = 520.dp)
                        )
                        Spacer(Modifier.height(18.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.VerifiedUser,
                                        contentDescription = null,
                                        tint = GoldContainer,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${student.status} • ${student.studentCode}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = "${student.subjects.size} Subjects",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldContainer,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    // Actions
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 520.dp)
                            .align(Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (onUpdatePhoto != null) {
                            OutlinedButton(
                                onClick = onUpdatePhoto,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("fullscreen_update_photo_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White)
                            ) {
                                Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Update Student Photo")
                            }
                        }
                        Button(
                            onClick = onExportPdf,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("fullscreen_export_id_pdf_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldAccent,
                                contentColor = Color(0xFF1F1600)
                            )
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Export PDF (Front & Back)")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IdField(label: String, value: String, modifier: Modifier = Modifier, mono: Boolean = false) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = if (mono) MaterialTheme.typography.labelLarge.copy(fontFamily = MaterialTheme.typography.labelSmall.fontFamily)
            else MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = if (mono) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StatusPill(
    label: String,
    containerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun ProgressRingCanvas(
    progress: Float,
    label: String,
    size: Dp = 74.dp,
    trackColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    indicatorColor: Color = MaterialTheme.colorScheme.primary
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(600),
        label = "ring_progress"
    )
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 8.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
            drawArc(
                color = indicatorColor,
                startAngle = -90f,
                sweepAngle = 360f * animated,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
fun PerformanceBarChartCanvas(
    items: List<Pair<String, Int>>,
    modifier: Modifier = Modifier
) {
    val primary = MaterialTheme.colorScheme.primary
    val gold = GoldAccent
    val track = MaterialTheme.colorScheme.surfaceVariant
    if (items.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.BarChart,
            title = "No exam scores yet",
            subtitle = "Submit and mark your first weekly exam to see your subject ranking chart."
        )
        return
    }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.forEachIndexed { idx, (subject, pct) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = subject.take(16),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    modifier = Modifier.width(110.dp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Canvas(
                    modifier = Modifier
                        .weight(1f)
                        .height(14.dp)
                ) {
                    val corner = CornerRadius(7.dp.toPx(), 7.dp.toPx())
                    drawRoundRect(color = track, size = size, cornerRadius = corner)
                    val barW = size.width * (pct.coerceIn(0, 100) / 100f)
                    drawRoundRect(
                        color = if (idx == 0) gold else primary,
                        topLeft = Offset.Zero,
                        size = Size(barW, size.height),
                        cornerRadius = corner
                    )
                }
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.width(38.dp)
                )
            }
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(6.dp))
                FilledTonalButton(onClick = onAction) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    iconTint: Color = MaterialTheme.colorScheme.primary,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
