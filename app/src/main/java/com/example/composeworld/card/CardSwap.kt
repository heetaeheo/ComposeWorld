package com.example.composeworld.card

import android.R
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlin.math.abs

@Composable
fun CardSwap(
    modifier: Modifier = Modifier
) {
    // 해당 progress는 0f에서부터 시작해서 각각의 카드를 스와이프를 할 때 1f까지 증가합니다.
    var progress by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(progress, animationSpec = spring())
    // FrontCardIndex: 이름에서 알 수 있듯이, 앞면 카드의 인덱스입니다.
    var frontCardIndex by remember { mutableIntStateOf(0) }
    // 해당 변수는 frontIndex와 유사하지만, 이것은 드래그하고 있는 카드의 인덱스 값입니다.
    var focusedCardIndex by remember { mutableIntStateOf(0) }
    // 카드와 스크린의 width을 선업합니다.
    val cardWidth = 300.dp
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(vertical = 340.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val cards = remember {
            listOf(
                SwappableCard(color = Color(0xFF0055AA)),
                SwappableCard(color = Color(0xFFAA5555)),
                SwappableCard(color = Color(0xFF22BB22)),
                SwappableCard(color = Color.Red),
                SwappableCard(color = Color(0xff4c1293)),
                SwappableCard(color = Color(0xffa9c81c)),
                SwappableCard(color = Color(0xffb6510a)),
                SwappableCard(color = Color(0xffb55274)),
            )
        }

        cards.forEachIndexed { index, card ->
            val animatedDrag by animateFloatAsState(card.dragAmountX, spring())
            // Depth는 끌어당긴 카드로부터 얼마나 멀리 떨어져 있는지를 나타냅니다.
            val depth = index - focusedCardIndex
            // 3번째 카드 부터는 0f를 주어서 안보이게 설정, 2번째 이상이 된다면 색을 주어서 뒤에 카드가 존재한다는 것을 인식하게 해줌
            val animatedAlpha by animateFloatAsState(
                targetValue = when {
                    depth == 2 -> 0.3f
                    depth >= 3 -> 0f
                    else -> 1f
                }, animationSpec = tween(500)
            )

            DemoCard(
                modifier = Modifier
                    .zIndex(100F - depth)
                    .graphicsLayer {
                        val defaultScale = 1F - (0.1F * index)
                        // 카드가 스와프된 이후에는 크기가 변경되면 안되므로, 이를 확인하기 위한 if문입니다.
                        val isSwapped = index < focusedCardIndex
                        // 카드가 스와이프되었으면 더 이상 크기를 조정하지 않음 (고정)
                        // 그렇지 않으면 드래그 진행도에 따라 스케일을 증가시킵니다.
                        val scaleIncrement = if (isSwapped) 0.1F * index
                        else (0.1F) * animatedProgress
                        // 최종적으로 적용할 스케일 계산
                        val scale = defaultScale + scaleIncrement
                        val scaleDownBy = 1F - scale
                        scaleX = scale
                        scaleY = scale

                        // 스케일이 줄어든 만큼 보정하여 Y축 위치를 올려줍니다.
                        // 카드가 작아지면 시각적으로 위로 올라오도록 조정
                        val extraTranslationByScale = (180 * scaleDownBy).dp.toPx() / 2F
                        // 기본적인 Y축 이동 계산 (카드가 쌓여 있는 간격)
                        val maxVerticalTranslation = 8.dp * index - (8.dp * animatedProgress)

                        // 전체 Y출 이동 계산 (위로 이동하므로 마이너스 부호)
                        translationY = -(maxVerticalTranslation.toPx() + extraTranslationByScale)
                        // 드래그된 거리만큼 X축으로 이동
                        translationX = animatedDrag
                        // 카드 투명도 적용 (멀어질수록 점점 투명하게 만듬)
                        alpha = animatedAlpha
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = {
                                // 현재 포커스된 카드를 가져오기
                                // 현재 드래그 중인 카드가 포커스 카드가 아닌 경우
                                val focusedCard = cards.getOrNull(focusedCardIndex) ?: return@detectDragGestures
                                val isPullingPrevCard = focusedCardIndex != index

                                // 이전 카드를 꺼내려면 더 많은 드래그가 필요 -> threshold 높입니다.
                                val threshold = if (isPullingPrevCard) 0.9F else 0.2F

                                // 카드가 기준 이상으로 드래그되었으면 페이지 이동
                                if (abs(focusedCard.dragAmountX) / cardWidth.toPx() > threshold) {
                                    // 오른쪽으로 넘겼을 경우
                                    if (focusedCard.dragAmountX > 0F) {
                                        frontCardIndex = focusedCardIndex - 1
                                        focusedCard.dragAmountX = ((screenWidth - cardWidth) / 2 + cardWidth).toPx()
                                    } else {
                                        // 왼쪽으로 넘겼을 경우
                                        frontCardIndex = focusedCardIndex + 1
                                        focusedCard.dragAmountX = -((screenWidth - cardWidth) / 2 + cardWidth).toPx()
                                    }
                                    progress = frontCardIndex.toFloat()
                                    focusedCardIndex = frontCardIndex
                                } else {
                                    // 드래그 거리 부족 -> 되돌리기
                                    focusedCard.dragAmountX = 0F
                                    progress = focusedCardIndex.toFloat()
                                }
                            }
                        ) { _, dragAmount ->

                            // 드래그 중일 때 처리
                            // 드래그 중에도 현재 포커스 카드 참조
                            // index가 다르면 이전 카드 끌어오는 중
                            val focusedCard = cards.getOrNull(focusedCardIndex) ?: return@detectDragGestures
                            val isPullingPrevCard = focusedCardIndex != index

                            // 드래그 방향이 왼쪽
                            if (dragAmount.x < 0F) {
                                // 마지막 카드이면 넘길 수 없음
                                if (index == cards.lastIndex) return@detectDragGestures
                                // 현재 드래그 양을 누적해줌
                                focusedCard.dragAmountX += dragAmount.x
                            } else {
                                // 드래그 방향이 오른쪽
                                val shouldFocusToPrevCard = focusedCard.dragAmountX >= 0F

                                // 이미 우측으로 밀려있는 카드 인지 확인
                                // true라면 이전 카드로 포커스를 변경해야함
                                if(shouldFocusToPrevCard) {
                                    // 이전 카드가 있다면 그 카드를 드래그하고 포커스를 이동
                                    // 아니면 그냥 현재 카드의 드래그 값만 누적
                                    cards.getOrNull(index-1)?.let { prevCard ->
                                        prevCard.dragAmountX += dragAmount.x
                                        focusedCardIndex = index - 1
                                    }
                                } else {
                                    focusedCard.dragAmountX += dragAmount.x
                                }
                            }
                            // 여기서 progress는 현재 스와이프 애니메이션의 진행도를 float 값으로 나타낸 것
                            progress = if (isPullingPrevCard){
                                -focusedCard.dragAmountX / cardWidth.toPx() + (index - 1)
                            } else {
                                -focusedCard.dragAmountX / cardWidth.toPx() + index
                            }
                        }
                    },
                width = cardWidth,
                color = card.color
            )


        }
    }
}

class SwappableCard(
    val color: Color
) {
    var dragAmountX by mutableFloatStateOf(0f)
}

@Composable
private fun DemoCard(
    modifier: Modifier = Modifier,
    width: Dp,
    color: Color
) {
    Column(
        modifier = modifier
            .size(width, 180.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(color)
            .padding(12.dp)
    ) {
        Text(
            text = "5167 5133 4070 8093",
            style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Medium),
            color = Color.White
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = "John Doe",
            style = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Light),
            color = Color.White
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun CardSwapPrev() {
    CardSwap()
}