# 내 건강 (my-health-app)

갤럭시 폰 + 갤럭시 핏을 쓰는 **나 한 사람**을 위한 건강관리·운동 안드로이드 앱입니다.
기획서: [docs/건강관리앱-기획서.md](docs/건강관리앱-기획서.md)

## 지금 들어 있는 기능 (1단계)

- Kotlin + Jetpack Compose 프로젝트
- Room DB: 하루 요약(`daily_summary`)을 휴대폰 안에 저장 (서버 없음)
- Health Connect 권한 요청·읽기: 심박, 안정 시 심박, 수면, 걸음 수, 혈압, 혈중산소, 운동 세션
- 홈 화면에 오늘 수치 표시
  - 혈압: 아침(정오 전 첫 측정) / 저녁(정오 이후 마지막 측정)
  - 지난밤 수면: 어제 18시~오늘 18시 사이에 끝난 가장 긴 수면 (여러 앱이 같은 잠을 기록해도 합치지 않음)
  - 안정 시 심박, 심박(최근·오늘 최저~최고·평균), 걸음 수, 혈중산소, 오늘 운동
- 앱을 열거나 다시 돌아올 때마다 자동으로 새로 읽고, 오른쪽 위 "새로고침"으로도 읽을 수 있음

## 준비할 것

1. **PC에 Android Studio 설치** — <https://developer.android.com/studio> 에서 최신 버전 설치.
   처음 실행 시 나오는 설치 마법사에서 Android SDK를 함께 설치합니다 (기본값 그대로).
2. **폰에서 개발자 모드·USB 디버깅 켜기**
   - 설정 → 휴대전화 정보 → 소프트웨어 정보 → **빌드번호**를 7번 누름 → "개발자 모드를 켰습니다"
   - 설정 → 개발자 옵션 → **USB 디버깅** 켜기
3. **건강 데이터 연결 켜기** (이 앱은 Health Connect에 모인 데이터를 읽습니다)
   - 갤럭시 핏 → Galaxy Wearable 앱으로 삼성 헬스와 동기화
   - 삼성 헬스: 설정 → Health Connect(또는 "연결된 서비스") → 걸음 수·수면·혈중산소 등 항목별 쓰기 허용
   - (혈압계를 쓰는 경우) OMRON connect: Health Connect 연결 켜기
   - 메뉴 이름은 앱 버전에 따라 조금 다를 수 있습니다.

## 빌드하고 폰에 설치하기

1. 이 저장소를 PC로 받기
   - Android Studio 첫 화면 → **Clone Repository** → URL에 `https://github.com/wooksna-collab/my-health-app` 입력 → Clone
   - (또는 GitHub에서 ZIP 다운로드 후 압축 풀고 **Open**으로 폴더 열기)
2. 프로젝트가 열리면 Android Studio가 자동으로 **Gradle Sync**를 합니다. 첫 실행은 필요한 파일을 내려받느라 몇 분 걸립니다.
   - "Android Gradle Plugin 업그레이드" 안내가 뜨면 지금은 닫아도 됩니다 (그대로도 빌드됩니다).
3. 폰을 USB로 PC에 연결 → 폰에 "USB 디버깅을 허용하시겠습니까?"가 뜨면 **허용**
4. Android Studio 위쪽 기기 목록에서 내 갤럭시를 고르고 ▶ **Run 'app'** 클릭
5. 폰에 **"내 건강"** 앱이 설치되고 바로 실행됩니다.

> 무선으로 설치하고 싶으면: 개발자 옵션 → **무선 디버깅** 켜기 → Android Studio 기기 목록 → *Pair Devices Using Wi-Fi* 에서 QR 코드로 연결.

### APK 파일로 설치하고 싶을 때

Android Studio 메뉴 **Build → Generate App Bundles or APKs → Generate APKs** →
완료 알림의 *locate* 를 누르면 `app/build/outputs/apk/debug/app-debug.apk` 가 보입니다.
이 파일을 폰으로 옮겨 열면 설치됩니다 ("출처를 알 수 없는 앱 설치" 허용 필요).

## 처음 실행했을 때

1. 홈 화면에 "건강 데이터 읽기 권한이 필요해요" → **권한 허용하기**
2. Health Connect 화면에서 **모두 허용** (항목별로 골라도 됩니다. 허용 안 한 항목은 "권한 없음"으로 표시)
3. 홈으로 돌아오면 오늘 수치가 보입니다. "기록 없음"이면 삼성 헬스에서 Health Connect 연결(항목별 쓰기 권한)이 켜져 있는지,
   갤럭시 핏이 삼성 헬스와 최근에 동기화했는지 확인하세요.
4. 나중에 권한을 바꾸려면 홈 아래쪽 **Health Connect 설정 열기**.
5. 수치가 안 나오면 홈 아래쪽 **연결 진단**을 여세요. 항목별로 권한 여부, 최근 7일 기록 수, 어느 앱이 보낸 기록인지(출처)가 나옵니다.
   기록이 0건이면 앱 문제가 아니라 삼성 헬스가 Health Connect로 아직 보내지 않는 상태입니다.

알아 둘 점: 심전도(ECG)는 Health Connect로 넘어오지 않아 이 앱에서 볼 수 없습니다.

## 비밀값(API 키) 관리

- API 키 같은 비밀값은 **절대 코드나 저장소에 넣지 않습니다.**
- 5단계에서 Claude API를 붙일 때는 프로젝트 맨 위 폴더의 `local.properties` 파일(이미 `.gitignore`에 포함, GitHub에 올라가지 않음)에
  `CLAUDE_API_KEY=...` 형태로 넣거나, 앱 설정 화면에서 입력해 휴대폰 안에 암호화 저장하는 방식으로 넣을 예정입니다.

## 개발 정보

| 항목 | 버전 |
|---|---|
| Android Gradle Plugin | 8.11.1 (Gradle 8.14.3) |
| Kotlin | 2.2.0 |
| compileSdk / targetSdk / minSdk | 36 / 36 / 28 |
| Health Connect | androidx.health.connect:connect-client 1.1.0 |
| Room | 2.7.2 |

코드 구조:

```
app/src/main/java/com/wooksna/myhealth/
├─ MainActivity.kt                 앱 시작 화면
├─ PermissionsRationaleActivity.kt Health Connect가 요구하는 개인정보 안내 화면
├─ MyHealthApp.kt                  DB·Health Connect 객체 보관
├─ data/
│  ├─ db/                          Room (AppDatabase, DailySummaryEntity, DAO)
│  ├─ health/                      Health Connect 접근 (권한, 읽기)
│  ├─ HealthRepository.kt          Health Connect → Room 저장
│  └─ SummaryRules.kt              아침/저녁 혈압, 지난밤 수면 고르는 규칙
└─ ui/home/                        홈 화면 (Compose)
```

단위 테스트: Android Studio에서 `app/src/test` 폴더 우클릭 → Run Tests
(또는 터미널에서 `./gradlew testDebugUnitTest`).
