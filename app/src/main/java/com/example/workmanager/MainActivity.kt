package com.example.workmanager

import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.workmanager.ui.theme.WorkManagerTheme
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.work.Constraints
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import androidx.work.WorkInfo
import androidx.work.NetworkType


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WorkManagerTheme {
                FileUploadScreen()
            }
        }
    }
}

@Composable
fun FileUploadScreen() {
    val context = LocalContext.current
    var selectedFileUri by remember { mutableStateOf<Uri?>(null) }
    var selectedFileName by remember { mutableStateOf("No file selected") }
    var uploadStatus by remember { mutableStateOf("select a file to upload") }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedFileUri = uri
            selectedFileName = getFileName(context, uri)
        } else {
            selectedFileUri = null
            selectedFileName = "No file selected"
            uploadStatus = "select a file to upload"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    )  {
        Text("File Upload using WorkManager",
           style = MaterialTheme.typography.headlineMedium
            )
        Spacer(modifier=Modifier.height(20.dp))
        Text("Selected File: $selectedFileName")
        Spacer(modifier=Modifier.height(20.dp))

        Button(
            onClick = {
                filePickerLauncher.launch("*/*")

            },
            modifier=Modifier.fillMaxWidth()
        ){
          Text("Select File")
        }
        Spacer(modifier=Modifier.height(12.dp))
        Button(
            onClick = {
               val fileUri=selectedFileUri
                if(fileUri==null){
                    uploadStatus="Please select a file first"
                    return@Button
                }
                val constraints = Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
                val uploadWorkRequest = OneTimeWorkRequestBuilder<UploadFileManager>()
                    .setInputData(
                        workDataOf(
                            "FILE_UPLOAD" to fileUri.toString(),
                            "FILE_NAME" to selectedFileName
                        )
                    )
                    .setConstraints(constraints)
                    .build()
                WorkManager.getInstance(context).enqueue(uploadWorkRequest)
                uploadStatus = "Uploading the file..."
                WorkManager
                    .getInstance(context)
                    .getWorkInfoByIdLiveData(uploadWorkRequest.id)
                    .observeForever { workInfo ->

                        if (workInfo != null) {
                            uploadStatus = when (workInfo.state) {

                                WorkInfo.State.ENQUEUED -> "Waiting for internet"

                                WorkInfo.State.RUNNING -> "Uploading file..."

                                WorkInfo.State.SUCCEEDED -> {
                                    workInfo.outputData.getString("RESULT")
                                        ?: "Upload completed"
                                }
                                WorkInfo.State.FAILED -> "Upload failed"

                                WorkInfo.State.CANCELLED -> "Upload cancelled"

                                WorkInfo.State.BLOCKED -> "Upload blocked"
                            }
                        }
                    }

            },
            modifier=Modifier.fillMaxWidth()


        ){
            Text("Upload File")
        }
        Spacer(modifier = Modifier.height(20.dp))

        Text(text = uploadStatus)
    }
}
fun getFileName(context: android.content.Context, uri: Uri): String {

    var fileName = "Selected File"

    val cursor = context.contentResolver.query(
        uri,
        null,
        null,
        null,
        null
    )

    cursor?.use {
        val nameIndex = it.getColumnIndex(OpenableColumns.DISPLAY_NAME)

        if (it.moveToFirst() && nameIndex >= 0) {
            fileName = it.getString(nameIndex)
        }
    }

    return fileName
}
