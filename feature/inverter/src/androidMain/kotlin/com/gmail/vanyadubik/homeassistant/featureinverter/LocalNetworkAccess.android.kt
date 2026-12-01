package com.gmail.vanyadubik.homeassistant.featureinverter

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

private const val ACCESS_LOCAL_NETWORK = "android.permission.ACCESS_LOCAL_NETWORK"
private const val FIRST_API_WITH_LOCAL_NETWORK_PERMISSION = 37

@Composable
actual fun rememberLocalNetworkAccess(enabled: Boolean, onGranted: () -> Unit): LocalNetworkAccess {
    val context = LocalContext.current
    val required = Build.VERSION.SDK_INT >= FIRST_API_WITH_LOCAL_NETWORK_PERMISSION
    var granted by remember {
        mutableStateOf(!required || ContextCompat.checkSelfPermission(context, ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED)
    }
    val currentOnGranted = rememberUpdatedState(onGranted)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { result ->
        granted = result
        if (result) currentOnGranted.value()
    }
    LaunchedEffect(enabled, granted) {
        if (enabled && !granted) launcher.launch(ACCESS_LOCAL_NETWORK)
    }
    return LocalNetworkAccess(isGranted = granted) { launcher.launch(ACCESS_LOCAL_NETWORK) }
}
