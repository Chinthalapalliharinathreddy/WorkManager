package com.example.workmanager

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.delay

class UploadFileManager(
    context: Context,
    workerParams: WorkerParameters
): CoroutineWorker(context, workerParams) {
    override suspend fun doWork():Result{
        val fileUriString = inputData.getString("FILE_UPLOAD")
        val fileName = inputData.getString("FILE_NAME") ?: "Unknown file name"
        if (fileUriString == null) {
            return Result.failure(
                workDataOf("ERROR" to "File Uri missing")
            )
        }
        return try{
            val fileUri=Uri.parse(fileUriString)
            Log.d("FILE_UPLOAD","Upload started")
            Log.d("FILE_UPLOAD","File Uri: $fileUri")
            Log.d("FILE_UPLOAD","File Name: $fileName")

            delay(5000)
            Log.d("FILE_UPLOAD","Upload completed")
            Result.success(
               workDataOf("RESULT" to "File '$fileName' uploaded successfully")
            )
        }catch (e: Exception){
            Log.e("FILE_UPLOAD","Upload failed",e)
          Result.retry()
        }
    }
}