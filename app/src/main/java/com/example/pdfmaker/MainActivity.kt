// Full MainActivity.kt file

package com.example.pdfmaker

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import coil.compose.rememberAsyncImagePainter
import com.example.pdfmaker.ui.theme.PDFMakerTheme
import java.io.File
import java.io.FileOutputStream
import java.util.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PDFMakerTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PDFMakerApp()
                }
            }
        }
    }
}

@Composable
fun PDFMakerApp() {
    val context = LocalContext.current
    var selectedImages by remember { mutableStateOf(mutableListOf<Uri>()) }
    var currentScreen by remember { mutableStateOf("home") }

    val pickImagesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        selectedImages.addAll(uris)
    }

    val takePictureLauncher = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        bitmap?.let {
            val uri = saveBitmapToCache(context, it)
            selectedImages.add(uri)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("PDF Maker") },
                backgroundColor = MaterialTheme.colors.primary,
                actions = {
                    IconButton(onClick = { pickImagesLauncher.launch("image/*") }) {
                        Icon(Icons.Default.Image, contentDescription = "Gallery")
                    }
                    IconButton(onClick = { takePictureLauncher.launch(null) }) {
                        Icon(Icons.Default.Camera, contentDescription = "Camera")
                    }
                }
            )
        },
        bottomBar = {
            BottomNavigation {
                BottomNavigationItem(
                    selected = currentScreen == "home",
                    onClick = { currentScreen = "home" },
                    icon = { Icon(Icons.Filled.Home, contentDescription = "Home") },
                    label = { Text("Home") }
                )
                BottomNavigationItem(
                    selected = currentScreen == "edit",
                    onClick = { currentScreen = "edit" },
                    icon = { Icon(Icons.Default.Edit, contentDescription = "Edit") },
                    label = { Text("Edit") }
                )
                BottomNavigationItem(
                    selected = currentScreen == "pdf",
                    onClick = { currentScreen = "pdf" },
                    icon = { Icon(Icons.Default.PictureAsPdf, contentDescription = "PDF") },
                    label = { Text("PDF") }
                )
                BottomNavigationItem(
                    selected = currentScreen == "share",
                    onClick = { currentScreen = "share" },
                    icon = { Icon(Icons.Default.Share, contentDescription = "Share") },
                    label = { Text("Share") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (currentScreen) {
                "home" -> HomeScreen(
                    pickImages = { pickImagesLauncher.launch("image/*") },
                    takePicture = { takePictureLauncher.launch(null) },
                    images = selectedImages
                )
                "edit" -> EditScreen(selectedImages)
                "pdf" -> PdfScreen(context, selectedImages)
                "share" -> ShareScreen(context)
            }
        }
    }
}

fun saveBitmapToCache(context: Context, bitmap: Bitmap): Uri {
    val file = File(context.cacheDir, "${UUID.randomUUID()}.jpg")
    FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
    }
    return file.toUri()
}

@Composable
fun HomeScreen(
    pickImages: () -> Unit,
    takePicture: () -> Unit,
    images: List<Uri>
) {
    val context = LocalContext.current
    val pdfFiles = remember { getAllSavedPdfs(context) }

    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)) {

        Text("Previously Saved PDFs", style = MaterialTheme.typography.h6)
        LazyColumn {
            items(pdfFiles) { file ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp)
                        .clickable {
                            val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", file)
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(uri, "application/pdf")
                                flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                            }
                            context.startActivity(intent)
                        },
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(file.name)
                    Icon(Icons.Default.ChevronRight, contentDescription = null)
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text("Selected Images", style = MaterialTheme.typography.h6)
        LazyColumn {
            items(images) { uri ->
                Image(
                    painter = rememberAsyncImagePainter(uri),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
fun EditScreen(images: List<Uri>) {
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Edit Screen - cropping coming soon!", style = MaterialTheme.typography.h6)
        LazyColumn {
            items(images) { uri ->
                Image(
                    painter = rememberAsyncImagePainter(uri),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                        .padding(8.dp)
                )
            }
        }
    }
}

@Composable
fun PdfScreen(context: Context, images: List<Uri>) {
    val pdfFile = remember { mutableStateOf<File?>(null) }

    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp)) {
        Button(onClick = {
            if (images.isNotEmpty()) {
                val pdf = createPdfFromImages(context, images)
                pdfFile.value = pdf
                Toast.makeText(context, "PDF Created: ${pdf.name}", Toast.LENGTH_SHORT).show()
            }
        }) {
            Text("Generate PDF")
        }
        pdfFile.value?.let {
            Text("PDF Saved: ${it.absolutePath}", modifier = Modifier.padding(top = 16.dp))
        }
    }
}

fun createPdfFromImages(context: Context, uris: List<Uri>): File {
    val pdfDocument = PdfDocument()
    uris.forEachIndexed { index, uri ->
        val bitmap = MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, index + 1).create()
        val page = pdfDocument.startPage(pageInfo)
        page.canvas.drawBitmap(bitmap, 0f, 0f, null)
        pdfDocument.finishPage(page)
    }

    val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "PDF_${System.currentTimeMillis()}.pdf")
    pdfDocument.writeTo(FileOutputStream(file))
    pdfDocument.close()
    return file
}

@Composable
fun ShareScreen(context: Context) {
    val file = remember { getLastGeneratedPdf(context) }
    Column(modifier = Modifier
        .fillMaxSize()
        .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Button(onClick = {
            file?.let {
                val uri = FileProvider.getUriForFile(context, context.packageName + ".provider", it)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Share PDF"))
            }
        }) {
            Text("Share PDF")
        }
    }
}

fun getLastGeneratedPdf(context: Context): File? {
    val folder = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
    return folder?.listFiles()?.maxByOrNull { it.lastModified() }
}

fun getAllSavedPdfs(context: Context): List<File> {
    val folder = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
    return folder?.listFiles()?.filter { it.extension == "pdf" }?.sortedByDescending { it.lastModified() } ?: emptyList()
}
