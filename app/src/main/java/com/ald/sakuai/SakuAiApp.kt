package com.ald.sakuai

import android.app.Application
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class SakuAiApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // PDF reading needs its font resources unpacked before the first file is opened.
        PDFBoxResourceLoader.init(this)
    }
}
