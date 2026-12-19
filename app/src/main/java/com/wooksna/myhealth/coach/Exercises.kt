package com.wooksna.myhealth.coach

/** 동작 강도. 안전 규칙이 이 값을 보고 오늘 할 수 있는 동작을 고른다. */
enum class Intensity { LIGHT, MODERATE, HIGH }

/** 그림에 같이 그릴 소품 */
enum class Prop { NONE, CHAIR, WALL, MAT }

/** 막대 인형의 관절 위치 (0~1 상자 안, y는 아래로 증가) */
data class Pose(
    val head: P, val neck: P, val hip: P,
    val lElbow: P, val lHand: P, val rElbow: P, val rHand: P,
    val lKnee: P, val lFoot: P, val rKnee: P, val rFoot: P,
) {
    fun shift(dx: Float = 0f, dy: Float = 0f, feetToo: Boolean = true) = Pose(
        head + P(dx, dy), neck + P(dx, dy), hip + P(dx, dy),
        lElbow + P(dx, dy), lHand + P(dx, dy), rElbow + P(dx, dy), rHand + P(dx, dy),
        lKnee + P(dx, dy), if (feetToo) lFoot + P(dx, dy) else lFoot,
        rKnee + P(dx, dy), if (feetToo) rFoot + P(dx, dy) else rFoot,
    )
}

data class P(val x: Float, val y: Float) {
    operator fun plus(o: P) = P(x + o.x, y + o.y)
}

data class Exercise(
    val id: String,
    val name: String,
    val intensity: Intensity,
    /** 숨을 참고 버티는 정적 동작(플랭크·월싯 등). 혈압약 복용 중에는 기본 제외. */
    val isometricHold: Boolean = false,
    /** 자세 설명 (순서대로) */
    val steps: List<String>,
    /** 주의점 */
    val cautions: List<String>,
    /** 운동 중 음성으로 한 번 읽어 줄 짧은 요령 */
    val voiceCue: String,
    val prop: Prop = Prop.NONE,
    val poseA: Pose,
    val poseB: Pose,
    /** 한 번 왕복(A→B→A)에 걸리는 시간. 호흡 리듬 안내에도 쓴다. */
    val cycleMillis: Int = 2400,
) {
    /** 영상은 앱에 넣지 않고 유튜브 검색으로 연결 (저작권) */
    val youtubeUrl: String
        get() = "https://www.youtube.com/results?search_query=" +
            java.net.URLEncoder.encode("$name 바른 자세", "UTF-8")
}

private val STAND = Pose(
    head = P(0.50f, 0.12f), neck = P(0.50f, 0.22f), hip = P(0.50f, 0.52f),
    lElbow = P(0.47f, 0.37f), lHand = P(0.46f, 0.50f), rElbow = P(0.53f, 0.37f), rHand = P(0.54f, 0.50f),
    lKnee = P(0.48f, 0.71f), lFoot = P(0.48f, 0.90f), rKnee = P(0.52f, 0.71f), rFoot = P(0.52f, 0.90f),
)

/** 앞에서 본 차렷 자세 (팔·다리를 양옆으로 벌릴 때) */
private val FRONT = STAND.copy(
    lElbow = P(0.42f, 0.36f), lHand = P(0.40f, 0.50f), rElbow = P(0.58f, 0.36f), rHand = P(0.60f, 0.50f),
    lKnee = P(0.46f, 0.71f), lFoot = P(0.45f, 0.90f), rKnee = P(0.54f, 0.71f), rFoot = P(0.55f, 0.90f),
)

private val SQUAT_DOWN = Pose(
    head = P(0.55f, 0.32f), neck = P(0.52f, 0.41f), hip = P(0.38f, 0.65f),
    lElbow = P(0.62f, 0.43f), lHand = P(0.74f, 0.43f), rElbow = P(0.63f, 0.44f), rHand = P(0.75f, 0.44f),
    lKnee = P(0.58f, 0.68f), lFoot = P(0.50f, 0.90f), rKnee = P(0.59f, 0.69f), rFoot = P(0.51f, 0.90f),
)
private val SQUAT_UP = STAND.copy(
    lElbow = P(0.60f, 0.25f), lHand = P(0.72f, 0.26f), rElbow = P(0.61f, 0.26f), rHand = P(0.73f, 0.27f),
)

private val MARCH_L = STAND.copy(
    lKnee = P(0.62f, 0.58f), lFoot = P(0.60f, 0.77f),
    lElbow = P(0.44f, 0.36f), lHand = P(0.40f, 0.47f), rElbow = P(0.56f, 0.36f), rHand = P(0.64f, 0.40f),
)
private val MARCH_R = STAND.copy(
    rKnee = P(0.62f, 0.58f), rFoot = P(0.60f, 0.77f),
    rElbow = P(0.44f, 0.36f), rHand = P(0.40f, 0.47f), lElbow = P(0.56f, 0.36f), lHand = P(0.64f, 0.40f),
)

private val LYING = Pose(
    head = P(0.14f, 0.84f), neck = P(0.22f, 0.87f), hip = P(0.50f, 0.88f),
    lElbow = P(0.32f, 0.89f), lHand = P(0.42f, 0.90f), rElbow = P(0.33f, 0.89f), rHand = P(0.43f, 0.90f),
    lKnee = P(0.64f, 0.72f), lFoot = P(0.72f, 0.90f), rKnee = P(0.65f, 0.72f), rFoot = P(0.73f, 0.90f),
)

private val QUAD = Pose(
    head = P(0.74f, 0.58f), neck = P(0.66f, 0.66f), hip = P(0.38f, 0.66f),
    lElbow = P(0.66f, 0.78f), lHand = P(0.66f, 0.90f), rElbow = P(0.67f, 0.78f), rHand = P(0.67f, 0.90f),
    lKnee = P(0.38f, 0.90f), lFoot = P(0.20f, 0.90f), rKnee = P(0.39f, 0.90f), rFoot = P(0.21f, 0.90f),
)

private val KNEE_PUSH_UP = Pose(
    head = P(0.80f, 0.60f), neck = P(0.70f, 0.66f), hip = P(0.45f, 0.78f),
    lElbow = P(0.70f, 0.78f), lHand = P(0.70f, 0.90f), rElbow = P(0.71f, 0.78f), rHand = P(0.71f, 0.90f),
    lKnee = P(0.30f, 0.90f), lFoot = P(0.15f, 0.82f), rKnee = P(0.31f, 0.90f), rFoot = P(0.16f, 0.82f),
)

private val WALL_OUT = Pose(
    head = P(0.66f, 0.15f), neck = P(0.62f, 0.24f), hip = P(0.48f, 0.54f),
    lElbow = P(0.72f, 0.28f), lHand = P(0.82f, 0.30f), rElbow = P(0.73f, 0.29f), rHand = P(0.82f, 0.31f),
    lKnee = P(0.42f, 0.72f), lFoot = P(0.36f, 0.90f), rKnee = P(0.43f, 0.72f), rFoot = P(0.37f, 0.90f),
)

object ExerciseCatalog {
    val all: List<Exercise> = listOf(
        Exercise(
            id = "march", name = "제자리 걷기", intensity = Intensity.LIGHT,
            steps = listOf("허리를 펴고 서서 무릎을 번갈아 골반 높이 가까이 올립니다.", "팔은 걸을 때처럼 자연스럽게 흔듭니다.", "코로 들이쉬고 입으로 내쉬며 리듬을 유지합니다."),
            cautions = listOf("무릎이 아프면 높이를 낮추세요.", "발바닥 전체로 부드럽게 착지하세요."),
            voiceCue = "무릎을 번갈아 들어 올리며 편하게 걸으세요.",
            poseA = MARCH_L, poseB = MARCH_R, cycleMillis = 1400,
        ),
        Exercise(
            id = "brisk_march", name = "빠르게 제자리 걷기", intensity = Intensity.MODERATE,
            steps = listOf("제자리 걷기를 조금 더 빠르게 합니다.", "팔을 크게 흔들어 심박을 올립니다.", "말은 할 수 있지만 노래는 어려운 정도가 적당합니다."),
            cautions = listOf("숨이 차서 말이 안 나오면 속도를 줄이세요.", "뛰지 말고 걷는 동작을 유지하세요."),
            voiceCue = "조금 빠르게 걸으세요. 말할 수 있을 정도면 적당합니다.",
            poseA = MARCH_L.copy(lKnee = P(0.64f, 0.55f), lFoot = P(0.62f, 0.74f)),
            poseB = MARCH_R.copy(rKnee = P(0.64f, 0.55f), rFoot = P(0.62f, 0.74f)),
            cycleMillis = 1000,
        ),
        Exercise(
            id = "arm_circles", name = "팔 돌리기", intensity = Intensity.LIGHT,
            steps = listOf("발을 어깨너비로 벌리고 섭니다.", "팔을 옆으로 뻗어 작은 원부터 크게 돌립니다.", "중간에 반대 방향으로 바꿉니다."),
            cautions = listOf("어깨가 아프면 원을 작게 하세요.", "어깨를 귀 쪽으로 으쓱하지 마세요."),
            voiceCue = "팔을 옆으로 뻗고 크게 원을 그리세요.",
            poseA = FRONT.copy(lElbow = P(0.38f, 0.24f), lHand = P(0.26f, 0.24f), rElbow = P(0.62f, 0.24f), rHand = P(0.74f, 0.24f)),
            poseB = FRONT.copy(lElbow = P(0.42f, 0.13f), lHand = P(0.40f, 0.03f), rElbow = P(0.58f, 0.13f), rHand = P(0.60f, 0.03f)),
        ),
        Exercise(
            id = "torso_twist", name = "몸통 돌리기", intensity = Intensity.LIGHT,
            steps = listOf("발을 어깨너비로 벌리고 팔을 가슴 앞에서 가볍게 굽힙니다.", "골반은 앞을 향한 채 상체만 좌우로 천천히 돌립니다."),
            cautions = listOf("허리에 통증이 있으면 범위를 줄이세요.", "반동을 주지 말고 천천히 하세요."),
            voiceCue = "골반은 고정하고 상체만 천천히 좌우로 돌리세요.",
            poseA = FRONT.copy(lElbow = P(0.38f, 0.30f), lHand = P(0.30f, 0.26f), rElbow = P(0.46f, 0.30f), rHand = P(0.36f, 0.28f)),
            poseB = FRONT.copy(lElbow = P(0.54f, 0.30f), lHand = P(0.64f, 0.28f), rElbow = P(0.62f, 0.30f), rHand = P(0.70f, 0.26f)),
            cycleMillis = 3000,
        ),
        Exercise(
            id = "squat", name = "스쿼트", intensity = Intensity.MODERATE,
            steps = listOf("발을 어깨너비로 벌리고 발끝은 살짝 바깥을 향합니다.", "의자에 앉듯 엉덩이를 뒤로 빼며 내려갑니다.", "허벅지가 바닥과 평행에 가까워지면 발뒤꿈치로 밀며 일어섭니다.", "내려갈 때 들이쉬고, 올라올 때 내쉽니다."),
            cautions = listOf("무릎이 안쪽으로 모이지 않게 발끝 방향과 맞추세요.", "숨을 참지 마세요.", "무릎이 아프면 깊이를 얕게 하세요."),
            voiceCue = "엉덩이를 뒤로 빼며 앉고, 내쉬면서 일어나세요. 숨은 참지 마세요.",
            poseA = SQUAT_UP, poseB = SQUAT_DOWN, cycleMillis = 3000,
        ),
        Exercise(
            id = "sit_to_stand", name = "의자 앉았다 일어서기", intensity = Intensity.LIGHT,
            steps = listOf("튼튼한 의자 앞에 섭니다.", "팔을 앞으로 뻗고 천천히 엉덩이가 의자에 닿을 때까지 앉습니다.", "내쉬면서 발뒤꿈치로 밀어 일어섭니다."),
            cautions = listOf("바퀴 달린 의자는 쓰지 마세요.", "어지러우면 앉아서 쉬세요."),
            voiceCue = "의자에 살짝 앉았다가 내쉬면서 일어나세요.",
            prop = Prop.CHAIR,
            poseA = SQUAT_UP, poseB = SQUAT_DOWN.shift(dy = -0.03f, feetToo = false), cycleMillis = 3200,
        ),
        Exercise(
            id = "wall_push_up", name = "벽 푸시업", intensity = Intensity.LIGHT,
            steps = listOf("벽에서 한 걸음 떨어져 서서 어깨 높이에 손을 짚습니다.", "몸을 일자로 유지하며 가슴을 벽 쪽으로 가져갑니다.", "내쉬면서 벽을 밀어 처음 자세로 돌아옵니다."),
            cautions = listOf("허리가 꺾이거나 엉덩이가 빠지지 않게 하세요.", "미끄럽지 않은 바닥에서 하세요."),
            voiceCue = "몸을 일자로 유지하고, 내쉬면서 벽을 미세요.",
            prop = Prop.WALL,
            poseA = WALL_OUT,
            poseB = WALL_OUT.copy(head = P(0.72f, 0.17f), neck = P(0.68f, 0.26f), hip = P(0.52f, 0.55f), lElbow = P(0.70f, 0.38f), rElbow = P(0.71f, 0.39f)),
        ),
        Exercise(
            id = "knee_push_up", name = "무릎 푸시업", intensity = Intensity.MODERATE,
            steps = listOf("매트에 무릎을 대고 손은 어깨보다 조금 넓게 짚습니다.", "머리부터 무릎까지 일자를 만듭니다.", "팔꿈치를 굽혀 가슴을 바닥 가까이 내립니다.", "내쉬면서 바닥을 밀어 올라옵니다."),
            cautions = listOf("손목이 아프면 벽 푸시업으로 바꾸세요.", "숨을 참지 마세요."),
            voiceCue = "몸을 일자로 유지하고, 내쉬면서 바닥을 밀어 올라오세요.",
            prop = Prop.MAT,
            poseA = KNEE_PUSH_UP,
            poseB = KNEE_PUSH_UP.copy(head = P(0.82f, 0.74f), neck = P(0.72f, 0.80f), hip = P(0.46f, 0.84f), lElbow = P(0.62f, 0.80f), rElbow = P(0.63f, 0.81f)),
        ),
        Exercise(
            id = "reverse_lunge", name = "뒤로 런지", intensity = Intensity.MODERATE,
            steps = listOf("바르게 서서 한 발을 뒤로 크게 뻗습니다.", "뒷무릎이 바닥 가까이 갈 때까지 내려갑니다.", "앞발 뒤꿈치로 밀며 일어서고, 다리를 번갈아 합니다."),
            cautions = listOf("균형이 불안하면 의자나 벽을 잡고 하세요.", "앞무릎이 안쪽으로 모이지 않게 하세요."),
            voiceCue = "한 발을 뒤로 뻗어 내려갔다가, 내쉬면서 일어나세요. 다리는 번갈아 합니다.",
            poseA = STAND,
            poseB = STAND.copy(
                head = P(0.50f, 0.26f), neck = P(0.50f, 0.36f), hip = P(0.48f, 0.66f),
                lElbow = P(0.48f, 0.50f), lHand = P(0.48f, 0.62f), rElbow = P(0.52f, 0.50f), rHand = P(0.52f, 0.62f),
                lKnee = P(0.64f, 0.70f), lFoot = P(0.64f, 0.90f), rKnee = P(0.38f, 0.88f), rFoot = P(0.24f, 0.90f),
            ),
            cycleMillis = 3200,
        ),
        Exercise(
            id = "glute_bridge", name = "브리지 (엉덩이 들기)", intensity = Intensity.LIGHT,
            steps = listOf("매트에 누워 무릎을 세우고 발은 골반 너비로 둡니다.", "내쉬면서 엉덩이를 들어 어깨-엉덩이-무릎이 일자가 되게 합니다.", "들이쉬며 천천히 내려옵니다."),
            cautions = listOf("허리를 과하게 젖히지 마세요.", "위에서 오래 버티지 말고 리듬 있게 반복하세요."),
            voiceCue = "내쉬면서 엉덩이를 들고, 들이쉬며 천천히 내려오세요.",
            prop = Prop.MAT,
            poseA = LYING,
            poseB = LYING.copy(hip = P(0.50f, 0.72f)),
            cycleMillis = 3000,
        ),
        Exercise(
            id = "bird_dog", name = "버드독", intensity = Intensity.LIGHT,
            steps = listOf("네발 기기 자세에서 손은 어깨 아래, 무릎은 골반 아래에 둡니다.", "오른팔과 왼다리를 천천히 뻗어 일자를 만듭니다.", "돌아와서 반대쪽을 합니다."),
            cautions = listOf("허리가 처지지 않게 배에 살짝 힘을 주세요.", "숨은 계속 쉬세요."),
            voiceCue = "팔과 반대쪽 다리를 천천히 뻗었다가 돌아오세요. 숨은 계속 쉬세요.",
            prop = Prop.MAT,
            poseA = QUAD,
            poseB = QUAD.copy(lElbow = P(0.80f, 0.62f), lHand = P(0.92f, 0.60f), rKnee = P(0.24f, 0.66f), rFoot = P(0.08f, 0.66f)),
            cycleMillis = 3600,
        ),
        Exercise(
            id = "calf_raise", name = "발뒤꿈치 들기", intensity = Intensity.LIGHT,
            steps = listOf("벽이나 의자를 가볍게 잡고 섭니다.", "발뒤꿈치를 천천히 최대한 들어 올립니다.", "천천히 내립니다."),
            cautions = listOf("빠르게 튕기지 말고 천천히 하세요."),
            voiceCue = "발뒤꿈치를 천천히 들었다가 내리세요.",
            prop = Prop.CHAIR,
            poseA = STAND, poseB = STAND.shift(dy = -0.04f).copy(lFoot = P(0.48f, 0.88f), rFoot = P(0.52f, 0.88f)),
            cycleMillis = 2000,
        ),
        Exercise(
            id = "side_leg_raise", name = "옆으로 다리 들기", intensity = Intensity.LIGHT,
            steps = listOf("의자 등받이를 잡고 섭니다.", "몸통을 세운 채 한쪽 다리를 옆으로 천천히 듭니다.", "천천히 내리고, 절반이 지나면 다리를 바꿉니다."),
            cautions = listOf("상체가 옆으로 기울지 않게 하세요."),
            voiceCue = "몸통을 세운 채 다리를 옆으로 천천히 들었다 내리세요.",
            prop = Prop.CHAIR,
            poseA = FRONT, poseB = FRONT.copy(rKnee = P(0.62f, 0.70f), rFoot = P(0.72f, 0.86f)),
            cycleMillis = 2600,
        ),
        Exercise(
            id = "hamstring_stretch", name = "허벅지 뒤 스트레칭", intensity = Intensity.LIGHT,
            steps = listOf("한 발을 앞으로 내밀어 뒤꿈치를 바닥에 대고 발끝을 세웁니다.", "허리를 편 채 엉덩이를 뒤로 빼며 상체를 숙입니다.", "편안하게 숨 쉬며 유지하고, 절반이 지나면 다리를 바꿉니다."),
            cautions = listOf("반동을 주지 마세요.", "당기는 느낌까지만, 아프면 멈추세요."),
            voiceCue = "허리를 펴고 천천히 숙이세요. 숨은 편하게 쉽니다.",
            poseA = STAND.copy(rKnee = P(0.60f, 0.72f), rFoot = P(0.68f, 0.90f)),
            poseB = STAND.copy(head = P(0.64f, 0.26f), neck = P(0.58f, 0.32f), hip = P(0.44f, 0.54f),
                lElbow = P(0.62f, 0.44f), lHand = P(0.64f, 0.56f), rElbow = P(0.63f, 0.45f), rHand = P(0.65f, 0.57f),
                lKnee = P(0.44f, 0.72f), lFoot = P(0.44f, 0.90f), rKnee = P(0.58f, 0.72f), rFoot = P(0.68f, 0.90f)),
            cycleMillis = 6000,
        ),
        Exercise(
            id = "calf_stretch", name = "종아리 스트레칭", intensity = Intensity.LIGHT,
            steps = listOf("벽을 짚고 한 발을 뒤로 뺍니다.", "뒷발 뒤꿈치를 바닥에 붙인 채 앞무릎을 굽힙니다.", "절반이 지나면 다리를 바꿉니다."),
            cautions = listOf("뒷발 뒤꿈치가 뜨지 않게 하세요."),
            voiceCue = "뒷발 뒤꿈치를 바닥에 붙이고 종아리를 늘려 주세요.",
            prop = Prop.WALL,
            poseA = WALL_OUT.copy(lKnee = P(0.56f, 0.72f), lFoot = P(0.58f, 0.90f), rKnee = P(0.40f, 0.72f), rFoot = P(0.32f, 0.90f)),
            poseB = WALL_OUT.copy(hip = P(0.52f, 0.56f), lKnee = P(0.62f, 0.72f), lFoot = P(0.58f, 0.90f), rKnee = P(0.40f, 0.73f), rFoot = P(0.32f, 0.90f)),
            cycleMillis = 6000,
        ),
        Exercise(
            id = "chest_stretch", name = "가슴 펴기 스트레칭", intensity = Intensity.LIGHT,
            steps = listOf("바르게 서서 양손을 등 뒤에서 깍지 낍니다.", "어깨를 뒤로 모으며 가슴을 엽니다.", "편하게 숨 쉬며 유지합니다."),
            cautions = listOf("어깨가 아프면 깍지 대신 손을 허리에 두세요."),
            voiceCue = "어깨를 뒤로 모으고 가슴을 활짝 여세요.",
            poseA = STAND.copy(lElbow = P(0.44f, 0.38f), lHand = P(0.42f, 0.50f), rElbow = P(0.45f, 0.38f), rHand = P(0.43f, 0.50f)),
            poseB = STAND.copy(neck = P(0.51f, 0.22f), lElbow = P(0.40f, 0.38f), lHand = P(0.34f, 0.52f), rElbow = P(0.41f, 0.38f), rHand = P(0.35f, 0.52f)),
            cycleMillis = 6000,
        ),
        Exercise(
            id = "deep_breathing", name = "심호흡", intensity = Intensity.LIGHT,
            steps = listOf("편하게 서거나 앉습니다.", "팔을 천천히 올리며 코로 4초 들이쉽니다.", "팔을 내리며 입으로 6초 내쉽니다."),
            cautions = listOf("어지러우면 앉아서 하세요."),
            voiceCue = "팔을 올리며 들이쉬고, 내리며 길게 내쉬세요.",
            poseA = FRONT,
            poseB = FRONT.copy(lElbow = P(0.40f, 0.14f), lHand = P(0.36f, 0.04f), rElbow = P(0.60f, 0.14f), rHand = P(0.64f, 0.04f)),
            cycleMillis = 10000,
        ),
        Exercise(
            id = "golf_swing_warmup", name = "스윙 몸풀기", intensity = Intensity.LIGHT,
            steps = listOf("클럽 없이 두 손을 모으고 어드레스 자세를 잡습니다.", "천천히 백스윙과 팔로스루를 반복합니다.", "크기를 조금씩 키웁니다."),
            cautions = listOf("처음부터 세게 휘두르지 마세요.", "허리보다 몸통 회전으로 돌리세요."),
            voiceCue = "천천히 작은 스윙부터 시작해 조금씩 크게 돌리세요.",
            poseA = FRONT.copy(lElbow = P(0.40f, 0.32f), lHand = P(0.32f, 0.22f), rElbow = P(0.44f, 0.32f), rHand = P(0.34f, 0.22f)),
            poseB = FRONT.copy(lElbow = P(0.58f, 0.30f), lHand = P(0.68f, 0.20f), rElbow = P(0.60f, 0.32f), rHand = P(0.70f, 0.22f)),
            cycleMillis = 3000,
        ),
        // ── 아래는 안전 규칙에 따라 기본으로 빠지는 동작 (목록에만 있고 루틴에서는 걸러짐) ──
        Exercise(
            id = "plank", name = "플랭크", intensity = Intensity.MODERATE, isometricHold = true,
            steps = listOf("팔꿈치와 발끝으로 몸을 일자로 버팁니다."),
            cautions = listOf("버티는 동안 숨을 참기 쉬워 혈압이 오를 수 있습니다."),
            voiceCue = "몸을 일자로 버티세요.",
            prop = Prop.MAT, poseA = KNEE_PUSH_UP, poseB = KNEE_PUSH_UP,
        ),
        Exercise(
            id = "burpee", name = "버피", intensity = Intensity.HIGH,
            steps = listOf("앉았다가 다리를 뒤로 뻗고, 다시 모아 점프합니다."),
            cautions = listOf("고강도 동작입니다."),
            voiceCue = "버피를 하세요.",
            poseA = SQUAT_UP, poseB = SQUAT_DOWN, cycleMillis = 1500,
        ),
        Exercise(
            id = "jump_squat", name = "점프 스쿼트", intensity = Intensity.HIGH,
            steps = listOf("스쿼트 후 힘껏 점프합니다."),
            cautions = listOf("고강도 동작입니다."),
            voiceCue = "점프 스쿼트를 하세요.",
            poseA = SQUAT_UP.shift(dy = -0.06f), poseB = SQUAT_DOWN, cycleMillis = 1500,
        ),
    )

    private val byId = all.associateBy { it.id }
    operator fun get(id: String): Exercise = byId.getValue(id)
    fun find(id: String): Exercise? = byId[id]
}
