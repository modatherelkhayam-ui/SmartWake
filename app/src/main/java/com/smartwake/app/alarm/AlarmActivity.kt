package com.smartwake.app.alarm

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Snooze
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.smartwake.app.ui.theme.SmartWakeTheme

class AlarmActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            )
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val destination = intent.getStringExtra(AlarmScheduler.EXTRA_DESTINATION) ?: "مشوارك"
        val targetTime = intent.getStringExtra(AlarmScheduler.EXTRA_TARGET_TIME) ?: "3:00 م"
        val leaveTime = intent.getStringExtra(AlarmScheduler.EXTRA_LEAVE_TIME) ?: ""
        val travelMin = intent.getIntExtra(AlarmScheduler.EXTRA_TRAVEL_MIN, 0)

        setContent {
            SmartWakeTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF0B1120), Color(0xFF0F2A33), Color(0xFF0B1120))
                                )
                            )
                            .padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .background(Color(0x3314B8A6), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF2DD4BF),
                                    modifier = Modifier.size(48.dp)
                                )
                            }

                            Text(
                                text = "وقت الصحيان دلوقتي!",
                                color = Color(0xFFF8FAFC),
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "عشان توصل $destination الساعة $targetTime",
                                color = Color(0xFFCBD5E1),
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center
                            )

                            Surface(
                                color = Color(0x331E293B),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("مدة الطريق", color = Color(0xFF94A3B8), fontSize = 13.sp)
                                        Text("$travelMin دقيقة", color = Color(0xFFFBBF24), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                    }
                                    if (leaveTime.isNotEmpty()) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("تتحرك الساعة", color = Color(0xFF94A3B8), fontSize = 13.sp)
                                            Text(leaveTime, color = Color(0xFF38BDF8), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(24.dp))

                            Button(
                                onClick = {
                                    stopService(Intent(this@AlarmActivity, AlarmSoundService::class.java))
                                    finish()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF14B8A6)),
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(60.dp)
                            ) {
                                Icon(Icons.Rounded.AlarmOff, contentDescription = null, tint = Color(0xFF042F2E))
                                Spacer(modifier = Modifier.size(10.dp))
                                Text("صحيت! إيقاف المنبّه", color = Color(0xFF042F2E), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = {
                                    stopService(Intent(this@AlarmActivity, AlarmSoundService::class.java))
                                    AlarmScheduler.scheduleSnooze(
                                        this@AlarmActivity, 5, destination, targetTime, leaveTime, travelMin
                                    )
                                    finish()
                                },
                                shape = RoundedCornerShape(20.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                            ) {
                                Icon(Icons.Rounded.Snooze, contentDescription = null, tint = Color(0xFFCBD5E1))
                                Spacer(modifier = Modifier.size(10.dp))
                                Text("غفوة 5 دقائق", color = Color(0xFFCBD5E1), fontSize = 16.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
