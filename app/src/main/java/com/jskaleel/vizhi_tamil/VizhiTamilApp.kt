package com.jskaleel.vizhi_tamil

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * The bundled traineddata is copied into place during onboarding (see
 * OnboardingViewModel) and lazily on the first scan, so no start-up work is needed.
 */
@HiltAndroidApp
class VizhiTamilApp : Application()
