/*
 * Copyright (c) Meta Platforms, Inc. and affiliates.
 * All rights reserved.
 *
 * This source code is licensed under the license found in the
 * LICENSE file in the root directory of this source tree.
 */

// MockDeviceKitScreen - DAT Testing Interface
//
// This screen allows developers to simulate wearable devices and test DAT functionality without
// hardware.

package com.meta.wearable.dat.externalsampleapps.cameraaccess.ui

import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.meta.wearable.dat.externalsampleapps.cameraaccess.R
import com.meta.wearable.dat.externalsampleapps.cameraaccess.mockdevicekit.MockDeviceInfo
import com.meta.wearable.dat.externalsampleapps.cameraaccess.mockdevicekit.MockDeviceKitViewModel

/**
 * Fake glasses for testing without hardware (Meta's MockDeviceKit; debug builds only). Restyled 28 Nov to match the
 * app: rounded cards in the theme's colours, paired buttons per control, readable status pills in light and dark.
 */
@Composable
fun MockDeviceKitScreen(
    modifier: Modifier = Modifier,
    viewModel: MockDeviceKitViewModel = viewModel(LocalActivity.current as ComponentActivity),
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()

  Column(
      modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    ScreenCard(Modifier.fillMaxWidth()) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            stringResource(R.string.mock_device_kit_title),
            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
        )
        StatusPill(stringResource(R.string.devices_paired_count, uiState.pairedDevices.size), good = uiState.pairedDevices.isNotEmpty())
      }
      Text(
          stringResource(R.string.mock_device_kit_description),
          style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
      )
      Button(
          onClick = { viewModel.pairRaybanMeta() }, enabled = uiState.pairedDevices.size < 3,
          modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp),
      ) { Text(stringResource(R.string.pair_rayban_meta), fontWeight = FontWeight.SemiBold) }
    }

    uiState.pairedDevices.forEach { deviceInfo -> MockDeviceCard(deviceInfo = deviceInfo, viewModel = viewModel) }
  }
}

/** A small rounded label: green-tinted when good, amber-tinted when something is missing (readable in both themes). */
@Composable
private fun StatusPill(text: String, good: Boolean, modifier: Modifier = Modifier) {
  val c = MaterialTheme.colorScheme
  Text(
      text,
      style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
      color = if (good) c.primary else c.onErrorContainer,
      modifier = modifier.background(if (good) c.surface else c.errorContainer, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 6.dp),
  )
}

/** One control as a label and two buttons side by side, e.g. Power: On / Off. */
@Composable
private fun ControlRow(label: String, first: String, onFirst: () -> Unit, second: String, onSecond: () -> Unit) {
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      Button(onClick = onFirst, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp)) { Text(first) }
      OutlinedButton(onClick = onSecond, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp)) { Text(second) }
    }
  }
}

/** A picker button with whether something is set, e.g. Select video · Camera feed set. */
@Composable
private fun MediaRow(button: String, onPick: () -> Unit, has: Boolean, yes: String, no: String) {
  Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
    OutlinedButton(onClick = onPick, modifier = Modifier.weight(1f).heightIn(min = 48.dp), shape = RoundedCornerShape(24.dp)) { Text(button) }
    StatusPill(if (has) yes else no, good = has)
  }
}

@Composable
private fun MockDeviceCard(
    deviceInfo: MockDeviceInfo,
    viewModel: MockDeviceKitViewModel,
) {
  val videoPickerLauncher =
      rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { selectedUri -> viewModel.setCameraFeed(deviceInfo, selectedUri) }
      }
  val imagePickerLauncher =
      rememberLauncherForActivityResult(contract = ActivityResultContracts.GetContent()) { uri: Uri? ->
        uri?.let { selectedUri -> viewModel.setCapturedImage(deviceInfo, selectedUri) }
      }

  ScreenCard(Modifier.fillMaxWidth()) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
          Text(deviceInfo.deviceName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Text(deviceInfo.deviceId, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        OutlinedButton(onClick = { viewModel.unpairDevice(deviceInfo) }, shape = RoundedCornerShape(24.dp)) {
          Text(stringResource(R.string.unpair), color = MaterialTheme.colorScheme.error)
        }
      }
      HorizontalDivider()
      ControlRow("Power", stringResource(R.string.power_on), { viewModel.powerOn(deviceInfo) }, stringResource(R.string.power_off), { viewModel.powerOff(deviceInfo) })
      ControlRow("Hinges", stringResource(R.string.unfold), { viewModel.unfold(deviceInfo) }, stringResource(R.string.fold), { viewModel.fold(deviceInfo) })
      ControlRow("Wearing", stringResource(R.string.don), { viewModel.don(deviceInfo) }, stringResource(R.string.doff), { viewModel.doff(deviceInfo) })
      HorizontalDivider()
      MediaRow(stringResource(R.string.select_video), { videoPickerLauncher.launch("video/*") }, deviceInfo.hasCameraFeed,
          stringResource(R.string.has_camera_feed), stringResource(R.string.no_camera_feed))
      MediaRow(stringResource(R.string.select_image), { imagePickerLauncher.launch("image/*") }, deviceInfo.hasCapturedImage,
          stringResource(R.string.has_captured_image), stringResource(R.string.no_captured_image))
    }
  }
}
