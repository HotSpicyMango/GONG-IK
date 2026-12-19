package com.mango.pubserve;

/** 스크롤을 보고 하단바를 작게 둘지 정한다. 멈춰 있을 때는 읽는 중이므로 다시 키우지 않는다. */
class BarShrink {
    private final float shrinkDistance;
    private final float growDistance;
    private int travelled = 0;
    private boolean compact = false;

    BarShrink(float density) {
        shrinkDistance = 12 * density;
        growDistance = 24 * density; // 읽다가 손가락이 살짝 밀린 정도로는 커지지 않게 더 길게 잡는다
    }

    boolean isCompact() {
        return compact;
    }

    // dy > 0이면 아래로 읽는 중. atEdge는 문서의 맨 위나 맨 끝에 닿았는지
    void scrolled(int dy, boolean atEdge) {
        if (atEdge) {
            grow();
            return;
        }
        if ((dy > 0) != (travelled > 0)) travelled = 0; // 방향이 바뀌면 새로 센다
        travelled += dy;
        if (travelled > shrinkDistance) compact = true;
        else if (travelled < -growDistance) compact = false;
    }

    void grow() {
        compact = false;
        travelled = 0;
    }
}
