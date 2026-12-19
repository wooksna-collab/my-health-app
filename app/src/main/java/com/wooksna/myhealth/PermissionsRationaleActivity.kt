package com.wooksna.myhealth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.wooksna.myhealth.ui.theme.MyHealthTheme

/**
 * Health Connect 권한 화면의 "개인정보처리방침" 링크로 열리는 안내 화면.
 * Health Connect는 이 화면이 없는 앱에는 권한을 주지 않는다.
 */
class PermissionsRationaleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyHealthTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier.safeDrawingPadding().padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            "건강 데이터 사용 안내",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text("이 앱은 본인 한 사람의 건강관리를 위한 개인용 앱입니다.")
                        Text(
                            "• 읽는 항목: 심박, 안정 시 심박, 수면, 걸음 수, 혈압, 혈중산소, 운동 세션\n" +
                                "• 읽은 데이터는 이 휴대폰 안(앱 내부 DB)에만 저장하며 서버로 보내지 않습니다.\n" +
                                "• 권한은 언제든 Health Connect 설정에서 끌 수 있습니다."
                        )
                        Button(onClick = { finish() }) { Text("닫기") }
                    }
                }
            }
        }
    }
}
